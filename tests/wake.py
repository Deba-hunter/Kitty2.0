"""Optional diagnostic using desktop Vosk and FFmpeg's built-in Flite voices."""
from pathlib import Path
import json,subprocess,vosk
root=Path(__file__).resolve().parents[1]
vosk.SetLogLevel(-1)
model=vosk.Model(str(root/'build'/'deps'/'assets'/'speech'))
grammar=json.dumps(["hey kitty","hello kitty","hey katie","hello kitty cat","hey google","hello there","[unk]"])
triggers=['hey kitty','hello kitty']
other=['the weather is hot today','please open the window','hey silly','okay kitty','hello everybody',
       'can you help me','a cat is sleeping','I want to go home','hello there','hello kitty cat','hey katie','hey google']
counts=[0,0]
for phrase in triggers+other:
    hits=[]
    for v in ['slt','rms','kal','awb','kal16']:
        source=f'flite=text={phrase}:voice={v},aresample=16000,apad=pad_dur=1.8'
        audio=subprocess.check_output(['ffmpeg','-loglevel','error','-f','lavfi','-i',source,'-ac','1','-f','s16le','-'])
        r=vosk.KaldiRecognizer(model,16000,grammar)
        for i in range(0,len(audio),2560):
            if r.AcceptWaveform(audio[i:i+2560]) and json.loads(r.Result()).get('text') in triggers:
                hits.append(v)
                counts[int(phrase in other)]+=1
                break
    print(phrase,len(hits),hits,flush=True)
print('Wake matches out of 10',counts[0])
print('Other phrase activations out of 60',counts[1])
