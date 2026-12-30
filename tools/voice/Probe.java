package games.ulpan.voiceprobe;

import android.app.Instrumentation;
import android.content.res.AssetFileDescriptor;
import android.os.Bundle;
import ai.onnxruntime.OnnxTensor;
import ai.onnxruntime.OrtEnvironment;
import ai.onnxruntime.OrtSession;
import java.io.*;
import java.nio.ByteBuffer;
import java.nio.FloatBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

public final class Probe extends Instrumentation {
    private Bundle args;

    @Override public void onCreate(Bundle arguments) {
        args = arguments;
        start();
    }

    private String input(String name) throws IOException {
        File file = new File(getTargetContext().getFilesDir(), name);
        if (!file.exists()) {
            try (InputStream src = getTargetContext().getAssets().open(name);
                 OutputStream dst = new FileOutputStream(file)) {
                byte[] buffer = new byte[65536];
                for (int n; (n = src.read(buffer)) != -1;) dst.write(buffer, 0, n);
            }
        }
        return file.getPath();
    }

    private static native int compare(String lib, String model, String fixtures, String out, String count);

    // Exercise the same Java API, JNI bridge and mapped-model path as NoaVoice.
    // This process exits before either of the timed native runs starts.
    private String checkBinding(String abi) throws Exception {
        String[] row;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(
                getTargetContext().getAssets().open("fixtures.tsv"), StandardCharsets.US_ASCII))) {
            row = reader.readLine().split("\t");
        }
        long[] tokens = new long[row.length - 4];
        for (int i = 0; i < tokens.length; i++) tokens[i] = Long.parseLong(row[4 + i]);
        long speaker = Long.parseLong(row[1]);
        float[] scales = {0.45f, Float.parseFloat(row[2]), 0.35f};
        int hop = Integer.parseInt(row[3]);
        OrtEnvironment env = OrtEnvironment.getEnvironment();
        try (AssetFileDescriptor file = getTargetContext().getAssets().openFd("seeded.onnx");
             FileInputStream in = file.createInputStream();
             OrtSession.SessionOptions options = new OrtSession.SessionOptions()) {
            ByteBuffer model = in.getChannel().map(FileChannel.MapMode.READ_ONLY, file.getStartOffset(), file.getLength());
            options.setIntraOpNumThreads(2);
            options.setInterOpNumThreads(1);
            if ("armeabi-v7a".equals(abi)) {
                options.addConfigEntry("optimization.disable_specified_optimizers", "CommonSubexpressionElimination");
            }
            try (OrtSession session = env.createSession(model, options);
                 OnnxTensor input = OnnxTensor.createTensor(env, new long[][] {tokens});
                 OnnxTensor lengths = OnnxTensor.createTensor(env, new long[] {tokens.length});
                 OnnxTensor sid = OnnxTensor.createTensor(env, new long[] {speaker});
                 OnnxTensor settings = OnnxTensor.createTensor(env, scales)) {
                Map<String, OnnxTensor> feeds = new HashMap<>();
                feeds.put("input", input);
                feeds.put("input_lengths", lengths);
                feeds.put("sid", sid);
                feeds.put("scales", settings);
                try (OrtSession.Result result = session.run(feeds)) {
                    FloatBuffer audio = ((OnnxTensor) result.get("output").get()).getFloatBuffer();
                    FloatBuffer ends = ((OnnxTensor) result.get("frame_ends").get()).getFloatBuffer();
                    if (ends.remaining() != tokens.length) throw new AssertionError("Wrong frame count");
                    float previous = 0;
                    while (ends.hasRemaining()) {
                        float frame = ends.get();
                        if (!Float.isFinite(frame) || frame < previous || frame != Math.floor(frame)) {
                            throw new AssertionError("Invalid speech boundary");
                        }
                        previous = frame;
                    }
                    int samples = audio.remaining();
                    if (previous * hop != samples) throw new AssertionError("Speech and frames differ");
                    float peak = 0;
                    while (audio.hasRemaining()) peak = Math.max(peak, Math.abs(audio.get()));
                    if (!Float.isFinite(peak) || peak <= 0) throw new AssertionError("Invalid speech");
                    return env.getVersion() + " " + row[0] + " tokens=" + tokens.length + " samples=" + samples;
                }
            }
        }
    }

    @Override public void onStart() {
        try {
            String engine = args.getString("engine");
            if ("binding".equals(engine)) {
                Bundle result = new Bundle();
                result.putString("binding", checkBinding(args.getString("abi")));
                finish(-1, result);
                return;
            }
            System.loadLibrary("probe");
            String model = args.getString("model");
            String lib = getTargetContext().getApplicationInfo().nativeLibraryDir;
            File out = new File(getTargetContext().getFilesDir(), model + "/" + engine + "/" + args.getString("pair"));
            String library = "candidate".equals(engine) ? "libonnxruntime.so" : "liboriginal.so";
            int rc = compare(lib + "/" + library, input(model + ".onnx"), input("fixtures.tsv"),
                             out.getPath(), args.getString("count"));
            finish(rc == 0 ? -1 : 0, new Bundle());
        } catch (Throwable failure) {
            throw new RuntimeException(failure);
        }
    }
}
