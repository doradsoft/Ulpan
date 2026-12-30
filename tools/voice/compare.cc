// Run one runtime per process. Link Apple frameworks with -DULPAN_ORT_STATIC.
// fixtures.py generates the inputs and checks the resulting PCM and frame boundaries.
#include <onnxruntime_c_api.h>

#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstdlib>
#include <filesystem>
#include <fstream>
#include <iomanip>
#include <iostream>
#include <sstream>
#include <string>
#include <string_view>
#include <vector>

#ifdef _WIN32
#define NOMINMAX
#include <windows.h>
#include <psapi.h>
#else
#include <dlfcn.h>
#include <sys/resource.h>
#endif
#ifdef __ANDROID__
#include <fcntl.h>
#include <sys/mman.h>
#include <sys/stat.h>
#include <unistd.h>
#endif

namespace fs = std::filesystem;
using Clock = std::chrono::steady_clock;
static const OrtApi* api;

static void require(bool valid, std::string_view message) {
    if (!valid) {
        std::cerr << message << '\n';
        std::exit(1);
    }
}

static void check(OrtStatus* status) {
    if (status) {
        std::cerr << api->GetErrorMessage(status) << '\n';
        api->ReleaseStatus(status);
        std::exit(1);
    }
}

static const OrtApiBase* load(const char* library) {
#ifdef ULPAN_ORT_STATIC
    require(std::string(library) == "-", "Pass - for a linked runtime");
    return OrtGetApiBase();
#else
#ifdef _WIN32
    auto handle = LoadLibraryA(library);
    require(handle != nullptr, "Could not load runtime DLL");
    auto get = reinterpret_cast<decltype(&OrtGetApiBase)>(GetProcAddress(handle, "OrtGetApiBase"));
#else
    auto handle = dlopen(library, RTLD_NOW | RTLD_LOCAL);
    if (!handle) require(false, dlerror());
    auto get = reinterpret_cast<decltype(&OrtGetApiBase)>(dlsym(handle, "OrtGetApiBase"));
#endif
    require(get != nullptr, "Missing OrtGetApiBase");
    return get();
#endif
}

static OrtSession* openModel(OrtEnv* env, OrtSessionOptions* options, const fs::path& model) {
    OrtSession* session = nullptr;
#ifdef __ANDROID__
    // Android passes a read-only mapping of the uncompressed APK asset to ONNX Runtime.
    int fd = open(model.c_str(), O_RDONLY);
    struct stat st{};
    require(fd >= 0 && fstat(fd, &st) == 0 && st.st_size > 0, "Cannot open model");
    void* bytes = mmap(nullptr, st.st_size, PROT_READ, MAP_PRIVATE, fd, 0);
    close(fd);
    require(bytes != MAP_FAILED, "Cannot map model");
    check(api->CreateSessionFromArray(env, bytes, st.st_size, options, &session));
    munmap(bytes, st.st_size);
#else
    check(api->CreateSession(env, model.c_str(), options, &session));
#endif
    return session;
}

static long long peakKiB() {
#ifdef _WIN32
    PROCESS_MEMORY_COUNTERS info{};
    require(GetProcessMemoryInfo(GetCurrentProcess(), &info, sizeof(info)), "Cannot read process memory");
    return info.PeakWorkingSetSize / 1024;
#else
    rusage usage{};
    require(getrusage(RUSAGE_SELF, &usage) == 0, "Cannot read peak RSS");
#ifdef __APPLE__
    return usage.ru_maxrss / 1024;
#else
    return usage.ru_maxrss;
#endif
#endif
}

static double elapsed(Clock::time_point start) {
    return std::chrono::duration<double, std::milli>(Clock::now() - start).count();
}

struct Reading {
    std::string name;
    int64_t speaker;
    float duration;
    int hop;
    std::vector<int64_t> tokens;
};

static std::vector<Reading> readings(const char* file) {
    std::ifstream in(file);
    std::vector<Reading> cases;
    std::string line;
    while (std::getline(in, line)) {
        std::istringstream row(line);
        Reading r{};
        row >> r.name >> r.speaker >> r.duration >> r.hop;
        int64_t token;
        while (row >> token) r.tokens.push_back(token);
        require(row.eof() && !r.name.empty() && !r.tokens.empty() && r.hop > 0 &&
                r.name.find_first_not_of("abcdefghijklmnopqrstuvwxyz_") == std::string::npos,
                "Invalid speech fixture");
        cases.push_back(r);
    }
    require(in.eof() && !cases.empty(), "Cannot read speech fixtures");
    return cases;
}

static const float* floats(OrtValue* result, size_t& count) {
    OrtTensorTypeAndShapeInfo* shape = nullptr;
    check(api->GetTensorTypeAndShape(result, &shape));
    ONNXTensorElementDataType type;
    check(api->GetTensorElementType(shape, &type));
    check(api->GetTensorShapeElementCount(shape, &count));
    api->ReleaseTensorTypeAndShapeInfo(shape);
    require(type == ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT && count > 0, "Invalid output tensor");
    const void* data = nullptr;
    check(api->GetTensorData(result, &data));
    return static_cast<const float*>(data);
}

static void save(const fs::path& file, const void* data, size_t bytes) {
    std::ofstream out(file, std::ios::binary);
    out.write(static_cast<const char*>(data), bytes);
    out.close();
    require(out.good(), "Cannot write " + file.string());
}

static void render(OrtSession* session, OrtMemoryInfo* memory, Reading& r,
                   const fs::path& output, std::ostream& metrics) {
    auto start = Clock::now();
    int64_t length = static_cast<int64_t>(r.tokens.size());
    float scales[] = {0.45f, r.duration, 0.35f};
    int64_t shape[] = {1, length}, three = 3;
    constexpr auto i64 = ONNX_TENSOR_ELEMENT_DATA_TYPE_INT64;
    OrtValue* inputs[4]{};
    check(api->CreateTensorWithDataAsOrtValue(memory, r.tokens.data(), length * sizeof(int64_t),
                                             shape, 2, i64, &inputs[0]));
    check(api->CreateTensorWithDataAsOrtValue(memory, &length, sizeof(length), shape, 1, i64, &inputs[1]));
    check(api->CreateTensorWithDataAsOrtValue(memory, &r.speaker, sizeof(r.speaker), shape, 1, i64, &inputs[2]));
    check(api->CreateTensorWithDataAsOrtValue(memory, scales, sizeof(scales), &three, 1,
                                             ONNX_TENSOR_ELEMENT_DATA_TYPE_FLOAT, &inputs[3]));
    const char* names[] = {"input", "input_lengths", "sid", "scales"};
    const char* outputs[] = {"output", "frame_ends"};
    OrtValue* results[2]{};
    auto inference = Clock::now();
    check(api->Run(session, nullptr, names, inputs, 4, outputs, 2, results));
    double runMs = elapsed(inference);
    for (auto value : inputs) api->ReleaseValue(value);

    size_t count, n;
    auto audio = floats(results[0], count);
    auto ends = floats(results[1], n);
    require(n == r.tokens.size(), "Missing frame boundaries");
    float previous = 0;
    for (size_t i = 0; i < n; ++i) {
        require(std::isfinite(ends[i]) && ends[i] >= previous && std::floor(ends[i]) == ends[i],
                "Invalid frame boundary");
        previous = ends[i];
    }
    require(static_cast<double>(previous) * r.hop == count, "Frame length differs from audio");
    float peak = 0;
    for (size_t i = 0; i < count; ++i) {
        require(std::isfinite(audio[i]), "Non-finite speech");
        peak = std::max(peak, std::abs(audio[i]));
    }
    require(peak > 0, "Empty speech");
    std::vector<int16_t> pcm(count);
    float gain = 29500.f / peak;
    require(std::isfinite(gain), "Invalid normalization gain");
    for (size_t i = 0; i < count; ++i) pcm[i] = static_cast<int16_t>(audio[i] * gain);
    double renderMs = elapsed(start);
    // Both native players change playback speed on the same samples, after inference.
    double duration = count * 1000.0 / 22050;
    metrics << runMs << '\t' << renderMs << '\t' << peakKiB() << '\t' << count << '\t'
            << n << '\t' << duration << '\t' << duration / 0.667f << '\n';
    save(output.string() + ".frames", ends, n * sizeof(float));
    save(output.string() + ".pcm", pcm.data(), count * sizeof(int16_t));
    for (auto value : results) api->ReleaseValue(value);
}

int main(int argc, char** argv) {
    require(argc == 5 || argc == 6,
            "Usage: compare <library|-> <model.onnx> <fixtures.tsv> <output-dir> [rounds]");
    int rounds = argc == 6 ? std::stoi(argv[5]) : 3;
    require(rounds > 0, "Expected a positive round count");
    auto cases = readings(argv[3]);
    fs::path folder(argv[4]);
    fs::create_directories(folder);
    std::ofstream metrics(folder / "metrics.tsv");
    metrics << std::setprecision(12)
            << "round\tcase\tversion\tload_ms\tsession_ms\tinference_ms\trender_ms\tpeak_rss_kib"
               "\tsamples\ttokens\tduration_ms\tslow_ms\n";
    auto start = Clock::now();
    auto base = load(argv[1]);
    api = base->GetApi(ORT_API_VERSION);
    require(api != nullptr, "Unsupported ONNX Runtime API version");
    OrtEnv* env = nullptr;
    OrtSessionOptions* options = nullptr;
    OrtMemoryInfo* memory = nullptr;
    check(api->CreateEnv(ORT_LOGGING_LEVEL_WARNING, "ulpan", &env));
    check(api->CreateCpuMemoryInfo(OrtArenaAllocator, OrtMemTypeDefault, &memory));
    check(api->CreateSessionOptions(&options));
    check(api->SetIntraOpNumThreads(options, 2));
    check(api->SetInterOpNumThreads(options, 1));
#if defined(__ANDROID__) && defined(__arm__)
    check(api->AddSessionConfigEntry(options, "optimization.disable_specified_optimizers",
                                     "CommonSubexpressionElimination"));
#endif
    double loadMs = elapsed(start);
    start = Clock::now();
    auto session = openModel(env, options, argv[2]);
    double sessionMs = elapsed(start);
    for (int round = 0; round < rounds; ++round) {
        for (auto& r : cases) {
            metrics << round << '\t' << r.name << '\t' << base->GetVersionString() << '\t'
                    << loadMs << '\t' << sessionMs << '\t';
            render(session, memory, r, folder / (std::to_string(round) + "-" + r.name), metrics);
        }
    }
    metrics.close();
    require(metrics.good(), "Cannot write metrics.tsv");
    api->ReleaseSession(session);
    api->ReleaseSessionOptions(options);
    api->ReleaseMemoryInfo(memory);
    api->ReleaseEnv(env);
    return 0;
}
