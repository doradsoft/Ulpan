"""Check the shipping operator list or propose the union with additional ONNX models."""

import argparse
from collections import defaultdict
from pathlib import Path

import onnx

HERE = Path(__file__).resolve().parent
ASSETS = HERE.parents[1] / "android/app/src/main/assets"


def model_ops(path):
    # Weights can be external. Only the graphs are needed to inspect the operators.
    model = onnx.load(path, load_external_data=False)
    if not model.opset_import:
        raise ValueError(f"{path} has no opset declarations")

    def walk(nodes, versions):
        for node in nodes:
            domain = node.domain or "ai.onnx"
            yield domain, versions[domain], node.op_type
            for attr in node.attribute:
                if attr.HasField("g"):
                    yield from walk(attr.g.node, versions)
                for graph in attr.graphs:
                    yield from walk(graph.node, versions)

    for group in (model, *model.functions):
        versions = {v.domain or "ai.onnx": v.version for v in group.opset_import}
        yield from walk(model.graph.node if group is model else group.node, versions)


def combined(models):
    # Keep existing optimizer fusions, including kernels absent from the raw graphs.
    ops = defaultdict(set)
    for line in (HERE / "noa.config").read_text(encoding="utf-8").splitlines():
        domain, opset, names = line.split(";")
        ops[domain, int(opset)].update(names.split(","))
    added = set()
    for model in models:
        for domain, opset, name in model_ops(model):
            if name not in ops[domain, opset]:
                added.add((domain, opset, name))
                ops[domain, opset].add(name)
    return ops, sorted(added)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("models", type=Path, nargs="*", help="Additional raw or optimized ONNX models")
    parser.add_argument("--output", type=Path, help="Write a proposed config instead of checking the existing list")
    args = parser.parse_args()
    required, missing = combined([*ASSETS.rglob("*.onnx"), *args.models])
    if args.output:
        config = "".join(f"{domain};{opset};{','.join(sorted(names))}\n"
                         for (domain, opset), names in sorted(required.items()))
        args.output.write_text(config, encoding="utf-8", newline="\n")
    elif missing:
        raise SystemExit("Missing from noa.config\n" + "\n".join(f"{d};{v};{n}" for d, v, n in missing))
