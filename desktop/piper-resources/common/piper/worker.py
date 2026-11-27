"""Internal Piper 1.8.0 worker. JSON is data only; no network or executable user input."""
import json, os, re, sys, time, wave
from pathlib import Path
import onnxruntime as ort
from piper import PiperVoice
from piper.config import PiperConfig, SynthesisConfig
from piper.voice import ESPEAK_DATA_DIR

MAX_TEXT_LENGTH = 120000
MAX_REQUEST_LENGTH = 1048576

base = Path(__file__).absolute().parent  # Keep the native short/junction alias; never expand it back to a long path.
output = Path(sys.argv[1]).resolve()
if not output.is_dir():
    raise RuntimeError("Pasta de áudio não encontrada")
started = time.perf_counter()
options = ort.SessionOptions()
options.intra_op_num_threads = 2
options.inter_op_num_threads = 1
options.execution_mode = ort.ExecutionMode.ORT_SEQUENTIAL
config = PiperConfig.from_dict(json.loads((base / "pt_BR-faber-medium.onnx.json").read_text(encoding="utf-8")))
voice = PiperVoice(config=config, session=ort.InferenceSession(str(base / "pt_BR-faber-medium.onnx"), sess_options=options, providers=["CPUExecutionProvider"]), espeak_data_dir=ESPEAK_DATA_DIR, download_dir=output)
print(json.dumps({"ready": True, "engine": "Piper", "voice": "Faber", "sampleRate": config.sample_rate, "loadMs": round((time.perf_counter()-started)*1000), "maxTextLength": MAX_TEXT_LENGTH}), flush=True)
for line in sys.stdin:
    request_id = None
    pending = None
    try:
        if len(line) > MAX_REQUEST_LENGTH:
            raise ValueError("Solicitação de voz excede o limite")
        data = json.loads(line)
        if set(data) != {"id", "text", "file"}:
            raise ValueError("Campos de síntese inválidos")
        request_id = data["id"]
        if type(request_id) is not int or request_id < 1:
            raise ValueError("Identificador inválido")
        text, name = data["text"], data["file"]
        if not isinstance(text,str) or not text.strip() or len(text) > MAX_TEXT_LENGTH:
            raise ValueError("Texto inválido")
        if not isinstance(name,str) or not re.fullmatch(r"synthesis-[0-9]+\.wav",name):
            raise ValueError("Nome de arquivo inválido")
        target = output / name
        pending = target.with_suffix(".pending")
        started = time.perf_counter()
        with wave.open(str(pending),"wb") as wav_file:
            voice.synthesize_wav(text,wav_file,syn_config=SynthesisConfig(normalize_audio=True,volume=1.0))
        os.replace(pending,target)
        with wave.open(str(target),"rb") as wav_file:
            frames, rate = wav_file.getnframes(), wav_file.getframerate()
        print(json.dumps({"id":request_id,"ok":True,"file":name,"frames":frames,"sampleRate":rate,"synthesisMs":round((time.perf_counter()-started)*1000)}),flush=True)
    except Exception as error:
        if pending is not None:
            pending.unlink(missing_ok=True)
        print(json.dumps({"id":request_id,"ok":False,"error":str(error)}),flush=True)
