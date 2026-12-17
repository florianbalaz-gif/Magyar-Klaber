"""Generate the original instrumental café soundtrack and a short game effect."""
import numpy as np
import wave, subprocess, tempfile, os
from pathlib import Path
from scipy.signal import butter, sosfilt
sr=44100
rng=np.random.default_rng(42)
out=Path(__file__).resolve().parents[1]/'app/src/main/res/raw'
out.mkdir(parents=True,exist_ok=True)
mode=os.environ.get("KL_POLICY_MUSIC","cafe")
beat=60/({"cafe":112,"bid":124,"final":132}[mode])
length=64*beat+2
mix=np.zeros(int(sr*length))
def note(start, midi, dur, instrument, gain):
    n=min(int(sr*(dur+.22)),len(mix)-int(start*sr))
    if n<=0:return
    t=np.arange(n)/sr
    f=440*2**((midi-69)/12)
    if instrument=='violin':
        phase=2*np.pi*f*t + (f*.0045/5.4)*np.sin(2*np.pi*5.4*t)
        sig=sum(a*np.sin(k*phase+.12*k) for k,a in enumerate([0,1,.52,.36,.23,.15,.10,.08,.05],0) if k)
        env=np.minimum(t/.065,1)*np.minimum(np.maximum(dur+.11-t,0)/.13,1)
    elif instrument=='bass':
        phase=2*np.pi*f*t
        sig=(np.sin(phase)+.35*np.sin(2*phase)+.16*np.sin(3*phase))*np.exp(-2.8*t)
        env=np.minimum(t/.012,1)*np.minimum(np.maximum(dur+.10-t,0)/.10,1)
    else:
        phase=2*np.pi*f*t
        if instrument=='cimbalom':
            sig=(np.sin(phase)+.55*np.sin(2.003*phase)+.31*np.sin(3.01*phase)+.22*np.sin(4.03*phase))*np.exp(-6*t)
        else:
            sig=(np.sin(phase)+.42*np.sin(2*phase)+.15*np.sin(3*phase))*np.exp(-3.8*t)
        env=np.minimum(t/.008,1)*np.minimum(np.maximum(dur+.14-t,0)/.14,1)
    pos=int(start*sr);mix[pos:pos+n]+=gain*sig*env
melody=[
 (74,1),(77,.5),(76,.5),(74,1),(69,1),(72,1),(74,1),(77,1.5),(76,.5),(74,1),(73,1),(69,1),(71,1),
 (72,1),(76,.5),(74,.5),(72,1),(67,1),(70,1),(72,1),(76,1.5),(74,.5),(72,1),(69,1),(73,1),(74,1),
 (77,1),(81,.5),(79,.5),(77,1),(74,1),(76,1),(74,1),(73,1),(69,1),(74,2),(72,1),(70,1),(69,1),(73,1),(74,2)]
for repeat in range(2):
    t=repeat*32
    scale=32/sum(d for _,d in melody)
    for pitch,d in melody:
        note(t*beat,pitch,d*scale*beat*.94,'violin',.13);t+=d*scale
chords=[(50,[57,62,65]),(48,[55,60,64]),(46,[53,58,62]),(45,[52,57,61]),
        (50,[57,62,65]),(48,[55,60,64]),(46,[53,58,62]),(45,[52,57,61])]
for bar,(bass,tones) in enumerate(chords*2):
    base=bar*4*beat
    for b in range(4):
        note(base+b*beat,bass+(7 if b==2 else 0),beat*.8,'bass',.15)
        if b in ((0,1,2,3) if mode=='final' else (1,2,3) if mode=='bid' else (1,3)):
            for j,p in enumerate(tones):note(base+b*beat+j*.012,p,beat*.68,'piano',.043)
        for j in range(2):
            pos=int((base+(b+j*.5)*beat)*sr);n=min(int(.13*sr),len(mix)-pos)
            noise=sosfilt(butter(2,[3500,10000],fs=sr,btype='bandpass',output='sos'),rng.normal(0,1,n))
            mix[pos:pos+n]+=(.022 if mode=="final" else .017 if mode=="bid" else .012)*noise*np.exp(-np.arange(n)/sr*35)
    for j in range(6):
        note(base+(1+j*.42)*beat,tones[j%3]+12,beat*.45,'cimbalom',.025)
# Short stereo-like room reflections
dry=mix.copy()
for delay,vol in [(.043,.13),(.089,.09),(.143,.055)]:
    shift=int(delay*sr);mix[shift:]+=dry[:-shift]*vol
mix=np.tanh(mix*1.5)
mix*=.88/max(1,np.max(np.abs(mix)))
with tempfile.NamedTemporaryFile(suffix='.wav') as f:
    with wave.open(f.name,'wb') as w:
        w.setparams((1,2,sr,0,'NONE','not compressed'));w.writeframes((mix*32767).astype('<i2').tobytes())
    subprocess.run(['ffmpeg','-loglevel','error','-y','-i',f.name,'-codec:a','libmp3lame','-b:a','128k',str(out/({'cafe':'cafe_quartet','bid':'cafe_reizen','final':'cafe_finale'}[mode]+'.mp3'))],check=True)
# Synthetic whip-like card-game accent
t=np.arange(int(sr*.28))/sr
noise=sosfilt(butter(2,[900,8500],fs=sr,btype='bandpass',output='sos'),rng.normal(0,1,len(t)))
fx=noise*np.exp(-((t-.045)/.018)**2)*.7+np.sin(2*np.pi*(180*t-210*t*t))*np.exp(-35*t)*.3
with wave.open(str(out/'trick_snap.wav'),'wb') as w:
    w.setparams((1,2,sr,0,'NONE','not compressed'));w.writeframes((np.clip(fx,-.9,.9)*32767).astype('<i2').tobytes())
