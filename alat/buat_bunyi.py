"""Semua bunyi Naqsya dibuat dari hitungan, tanpa rekaman orang lain. Bahan: kayu, air, kertas, bambu, rebana kecil, lonceng kaca.

Dijalankan di folder kosong yang berisi folder wav/. Yang dipakai aplikasi (pilihan 1 Januari 2027): ketuk-1, hitung2-0 sampai 9,
benar-2, belum-2, kertas-2, gores-2, bintang-0, waktu-2, disimpan sebagai res/raw/bunyi_*.ogg (ffmpeg -c:a libvorbis -q:a 4)."""
import numpy as np, subprocess, json, base64, os
from scipy.signal import butter, sosfilt
from scipy.io import wavfile
R=44100; rng=np.random.default_rng(7)
def t(d): return np.arange(int(R*d))/R
def halus(x,a=.0015,z=.012):
    n=int(R*a); m=int(R*z); x=x.copy(); x[:n]*=np.linspace(0,1,n); x[-m:]*=np.linspace(1,0,m); return x
def saring(x,lo,hi,o=2): return sosfilt(butter(o,[lo,hi],'band',fs=R,output='sos'),x)
def batang(f,d=.45,keras=.25,mod=((1,1,1),(3.93,.28,.32),(9.2,.10,.12))):  # batang kayu, seperti gambang
    x=t(d); y=sum(a*np.sin(2*np.pi*f*k*x)*np.exp(-x/(d*.28*q)) for k,a,q in mod if f*k<16000)
    k=rng.normal(size=len(x))*np.exp(-x/.003); return halus(y+keras*saring(k,500,5000)*.8)
def kayu(f=900,d=.09): return batang(f,d,.5,((1,1,.7),(1.52,.5,.5),(2.7,.25,.3)))
def air(f=520,naik=1.9,d=.16):  # tetes air: nada melengkung naik
    x=t(d); g=f*(1+(naik-1)*(x/d)**1.6); return halus(np.sin(2*np.pi*np.cumsum(g)/R)*np.exp(-x/(d*.33)),.004)
def lembut(f=210,d=.13):
    x=t(d); g=f*(1+.5*np.exp(-x/.015)); p=2*np.pi*np.cumsum(g)/R; return halus((np.sin(p)+.3*np.sin(2*p)+.12*np.sin(3*p))*np.exp(-x/(d*.28)),.003)
def bambu(f,d=.5): return batang(f,d,.35,((1,1,.8),(2.01,.35,.5),(4.9,.16,.2)))
def kaca(f,d=.7): return halus(sum(a*np.sin(2*np.pi*f*k*t(d))*np.exp(-t(d)/(d*q)) for k,a,q in((1,1,.25),(2.76,.35,.13),(5.4,.15,.07)) if f*k<17000),.002,.05)
def kertas(d=.22,a=900,b=6500,puncak=.35):
    x=t(d)/d; env=np.where(x<puncak,(x/puncak)**2,((1-x)/(1-puncak))**1.7); n=saring(rng.normal(size=len(x)),a,b)
    kres=np.repeat(rng.uniform(.45,1,int(d*400)+1),R//400+1)[:len(x)]; kres=np.convolve(kres,np.ones(60)/60,'same'); return halus(n*env*kres*.5,.003)
def rebana(tak=False,d=.28):
    x=t(d); f=420 if tak else 215; y=sum(a*np.sin(2*np.pi*f*k*x*(1+.04*np.exp(-x/.02)))*np.exp(-x/(d*q)) for k,a,q in((1,1,.25),(1.59,.5,.14),(2.14,.35,.1),(2.65,.2,.08)))
    return halus(y+saring(rng.normal(size=len(x)),800,6000)*np.exp(-x/.006)*(.9 if tak else .3))
def gemerincing(d=.5,n=9):
    y=np.zeros(int(R*d)); 
    for i in range(n):
        f=rng.uniform(4200,8800); s=int(R*(i/n)**1.3*d*.55); z=t(.22); g=sum(np.sin(2*np.pi*f*k*z+rng.uniform(0,6))*a for k,a in((1,1),(1.31,.7),(1.73,.4)) if f*k<17000)*np.exp(-z/.035)*(1-.55*i/n); e=min(len(y),s+len(g)); y[s:e]+=g[:e-s]
    return halus(y,.002,.05)
def rangkai(*b,ruang=0):  # (mulai detik, bunyi, keras)
    n=max(int(R*s)+len(y) for s,y,_ in b); o=np.zeros(n)
    for s,y,k in b: i=int(R*s); o[i:i+len(y)]+=y/np.abs(y).max()*k
    return o
NADA=lambda n,d=523.25: d*2**(n/12)
PENTA=[0,2,4,7,9,12,14,16,19,21]  # lima nada yang selalu serasi
B={}
B['ketuk']=[kayu(880),air(560,1.7,.11),lembut(430,.09)]
for v,f in enumerate((lambda n:batang(NADA(n,392),.5),lambda n:air(NADA(n,330),1.55,.2),lambda n:bambu(NADA(n,330),.45))): B[f'hitung{v}']=[f(n) for n in PENTA]
B['benar']=[rangkai((0,batang(NADA(7),.35),.8),(.13,batang(NADA(12),.6),1)),
 rangkai((0,rebana(),.9),(.14,rebana(True),.7),(.25,rebana(True),.6),(.38,rebana(),1),(.38,gemerincing(.3,5),.25)),
 rangkai((0,kaca(NADA(12),.5),.7),(.1,kaca(NADA(16),.5),.75),(.2,kaca(NADA(19),.8),.9))]
B['belum']=[rangkai((0,lembut(290,.2),1),),rangkai((0,air(430,.62,.24),1),),rangkai((0,bambu(NADA(-5,392),.25),.8),(.15,bambu(NADA(-9,392),.35),.8))]
B['kertas']=[kertas(.26),kertas(.13,1500,8000,.2),rangkai((0,kertas(.15,1200,6000,.6),.7),(.13,kayu(420,.06),.5))]
B['gores']=[rangkai((0,batang(NADA(12),.4),1),),rangkai((0,air(620,2.2,.18),1),),rangkai((0,kaca(NADA(19),.35),.6),(.07,kaca(NADA(24),.5),.8))]
B['bintang']=[rangkai(*[(i*.06,batang(NADA(n),.4),.5+.05*i) for i,n in enumerate((0,4,7,12,16))],(.34,gemerincing(.6,11),.45)),
 rangkai((0,rebana(),.8),(.16,rebana(True),.6),(.32,rebana(),.9),(.32,gemerincing(.7,14),.6)),
 rangkai(*[(i*.075,kaca(NADA(n),.7),.45+.06*i) for i,n in enumerate((7,12,16,19,24))])]
B['waktu']=[rangkai((0,bambu(NADA(7,392),.7),.8),(.42,bambu(NADA(4,392),.7),.75),(.84,bambu(NADA(0,392),.9),.8)),
 rangkai(*[(i*.5+j*.085,kayu(1000,.07),.9-.25*j) for i in range(2) for j in range(2)]),
 rangkai((0,kaca(NADA(7,392),1.2),.7),(.55,kaca(NADA(0,392),1.5),.8))]
KERAS={'ketuk':-20,'hitung':-15,'benar':-14,'belum':-18,'kertas':-22,'gores':-17,'bintang':-14,'waktu':-16}
def kerasnya(x):  # tenaga 50 milidetik terkuat
    x=sosfilt(butter(2,300,'high',fs=R,output='sos'),x); w=int(R*.05); e=np.convolve(x**2,np.ones(w)/w,'valid') if len(x)>w else np.array([np.mean(x**2)]); return 10*np.log10(e.max()+1e-12)
H={}
for k,l in B.items():
    q=KERAS[k.rstrip('012')]
    for i,x in enumerate(l):
        x=x*10**((q-kerasnya(x))/20); p=np.abs(x).max()
        if p>.9: x*=.9/p
        x=np.concatenate([x,np.zeros(int(R*.03))]); n=f'{k}-{i}'; wavfile.write(f'wav/{n}.wav',R,(x*32767).astype(np.int16))
        subprocess.run(['ffmpeg','-v','error','-y','-i',f'wav/{n}.wav','-ac','1','-b:a','96k',f'wav/{n}.mp3'],check=True); H[n]='data:audio/mpeg;base64,'+base64.b64encode(open(f'wav/{n}.mp3','rb').read()).decode()
        if not k.startswith('hitung') or i in(0,9): print(f'{n:12} {len(x)/R:.2f} dtk puncak {np.abs(x).max():.2f} tenaga {kerasnya(x):.1f} dB pusat {np.sum(np.fft.rfftfreq(len(x),1/R)*np.abs(np.fft.rfft(x)))/np.sum(np.abs(np.fft.rfft(x))):.0f} Hz')
json.dump(H,open('suara.json','w')); print(len(H),'berkas',sum(os.path.getsize(f'wav/{n}.mp3') for n in H)//1024,'KB')
