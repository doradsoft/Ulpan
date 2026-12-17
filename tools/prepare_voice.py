# /// script
# requires-python = "==3.12.*"
# dependencies = ["numpy==2.2.6", "onnx==1.18.0"]
# ///
"""Rebuild the bundled Hebrew voice with uv run tools/prepare_voice.py."""

import hashlib
from pathlib import Path
from urllib.request import urlopen

import numpy as np
import onnx
from onnx import TensorProto, helper, numpy_helper

SOURCE = (
    "https://huggingface.co/thewh1teagle/piper-he-noa/resolve/"
    "23f8e06909e9a1e562a50f99df63e3785451379a/he_IL-noa-medium.onnx"
)
SHA256 = "83b18c0b8fad6ac00fcea5c5bdf3c1fdbec182f9eadad9f97bc423ab4e22be7d"
DEST = Path(__file__).resolve().parents[1] / "android/app/src/main/assets/noa.onnx"


def prepare(source: bytes) -> None:
    if hashlib.sha256(source).hexdigest() != SHA256:
        raise ValueError("Unexpected voice model checksum")
    model = onnx.load_model_from_string(source)
    graph = model.graph
    # Pack large weight tensors independently per channel. Constant folding
    # restores them once at session creation. Speech computation stays float.
    unpack = []
    for tensor in list(graph.initializer):
        if tensor.data_type != TensorProto.FLOAT or len(tensor.dims) < 2 or len(tensor.raw_data) < 8192:
            continue
        name = tensor.name
        values = numpy_helper.to_array(tensor)
        scale = np.abs(values).max(axis=tuple(range(1, values.ndim)), keepdims=True) / 127
        scale[scale == 0] = 1
        packed = np.rint(values / scale).astype(np.int8)
        tensor.CopyFrom(numpy_helper.from_array(packed, name + ".int8"))
        graph.initializer.append(numpy_helper.from_array(scale, name + ".scale"))
        unpack.extend([
            helper.make_node("Cast", [name + ".int8"], [name + ".float"], to=TensorProto.FLOAT),
            helper.make_node("Mul", [name + ".float", name + ".scale"], [name]),
        ])
    unpack.extend(graph.node)
    del graph.node[:]
    graph.node.extend(unpack)

    # Reuse the duration predictor's cumulative frame boundaries for read-along.
    boundaries = next(n.output[0] for n in graph.node if n.name == "/CumSum")
    graph.node.append(helper.make_node("Identity", [boundaries], ["frame_ends"]))
    graph.output.append(helper.make_tensor_value_info("frame_ends", TensorProto.FLOAT, [1, 1, "phonemes"]))
    onnx.checker.check_model(model)
    onnx.save(model, DEST)
    print(f"{DEST.name} {DEST.stat().st_size:,} bytes")


if __name__ == "__main__":
    with urlopen(SOURCE, timeout=120) as response:
        prepare(response.read())
