package ua.skycalm.app;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.io.*;
import java.util.Random;

/**
 * Game sounds synthesised in code (no audio files in the APK): punchy gun shot, deep explosion,
 * SAM launch, seamless drone buzz, plus coin chime, upgrade chord and tactical wave ping.
 */
final class Sfx {
 static final int RATE=22050;
 private SoundPool pool;private int shot,boom,sam,buzz,coin,upg,wave,buzzStream;private boolean ready;
 Sfx(Context c){
  try{
   pool=new SoundPool.Builder().setMaxStreams(10).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
   File dir=new File(c.getCacheDir(),"sfx");dir.mkdirs();
   shot=pool.load(write(new File(dir,"shot2.wav"),genShot()),1);
   boom=pool.load(write(new File(dir,"boom2.wav"),genBoom()),1);
   sam=pool.load(write(new File(dir,"sam2.wav"),genSam()),1);
   coin=pool.load(write(new File(dir,"coin.wav"),genCoin()),1);
   upg=pool.load(write(new File(dir,"upg.wav"),genUpgrade()),1);
   wave=pool.load(write(new File(dir,"wave.wav"),genWave()),1);
   buzz=pool.load(write(new File(dir,"buzz.wav"),genBuzz()),1);
   pool.setOnLoadCompleteListener((p,id,status)->{if(id==buzz)ready=true;});
  }catch(Exception e){pool=null;}
 }
 void shot(){if(pool!=null)pool.play(shot,0.34f,0.34f,1,0,0.92f+(float)Math.random()*0.16f);}
 void boom(float vol){if(pool!=null)pool.play(boom,vol,vol,2,0,0.86f+(float)Math.random()*0.24f);}
 void sam(){if(pool!=null)pool.play(sam,0.62f,0.62f,2,0,1f);}
 void coin(){if(pool!=null)pool.play(coin,0.28f,0.28f,1,0,0.96f+(float)Math.random()*0.1f);}
 void upgrade(){if(pool!=null)pool.play(upg,0.55f,0.55f,3,0,1f);}
 void wave(boolean boss){if(pool!=null)pool.play(wave,0.48f,0.48f,2,0,boss?0.78f:1f);}
 /** Buzz loudness follows the number of drones in the sky; 0 stops it. */
 void buzz(float vol){
  if(pool==null||!ready)return;
  if(vol<=0){if(buzzStream!=0){pool.stop(buzzStream);buzzStream=0;}return;}
  if(buzzStream==0)buzzStream=pool.play(buzz,vol,vol,0,-1,1f);else pool.setVolume(buzzStream,vol,vol);
 }
 void stopAll(){buzz(0);if(pool!=null)pool.autoPause();}
 void resume(){if(pool!=null)pool.autoResume();}
 void release(){if(pool!=null){pool.release();pool=null;}}

 static short[] genShot(){int n=RATE/11;short[] s=new short[n];Random r=new Random(1);double lp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.exp(-t*8.5);lp=lp*0.50+(r.nextDouble()*2-1)*0.50;double crack=Math.sin(2*Math.PI*(180-110*t)*i/RATE)*Math.exp(-t*18);double thump=Math.sin(2*Math.PI*78*i/RATE)*Math.exp(-t*13);s[i]=(short)(Math.max(-1,Math.min(1,(lp*0.75+crack*0.5+thump*0.65)*env))*30000);}
  return s;}
 static short[] genBoom(){int n=(int)(RATE*1.0);short[] s=new short[n];Random r=new Random(2);double lp=0,hp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.exp(-t*4.0)*(i<160?i/160.0:1);double noise=r.nextDouble()*2-1;lp=lp*0.92+noise*0.08;hp=noise-lp;double sub=Math.sin(2*Math.PI*(56-22*t)*i/RATE)*Math.exp(-t*5.5);double debris=hp*Math.exp(-t*9)*0.22;s[i]=(short)(Math.max(-1,Math.min(1,(lp*4.2+sub*0.85+debris)*env))*31000);}
  return s;}
 static short[] genSam(){int n=(int)(RATE*0.75);short[] s=new short[n];Random r=new Random(3);double lp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.min(1,t*14)*Math.exp(-t*2.4);lp=lp*0.68+(r.nextDouble()*2-1)*0.32;double whistle=Math.sin(2*Math.PI*(540+1050*t)*i/RATE)*0.18;s[i]=(short)(Math.max(-1,Math.min(1,(lp*0.95+whistle)*env))*27000);}
  return s;}
 static short[] genCoin(){int n=(int)(RATE*0.24);short[] s=new short[n];
  for(int i=0;i<n;i++){double t=(double)i/n,f=t<0.42?987.77:1318.51,lt=t<0.42?t/0.42:(t-0.42)/0.58;double env=Math.min(1,lt*18)*Math.exp(-lt*4.8);double v=Math.sin(2*Math.PI*f*i/RATE)+0.25*Math.sin(4*Math.PI*f*i/RATE);s[i]=(short)(Math.max(-1,Math.min(1,v*env*0.75))*24000);}
  return s;}
 static short[] genUpgrade(){int n=(int)(RATE*0.42);short[] s=new short[n];double[] notes={523.25,659.25,783.99};
  for(int i=0;i<n;i++){double t=(double)i/n,v=0;for(int k=0;k<notes.length;k++){double start=k*0.22;if(t>=start){double lt=(t-start)/(1-start);v+=Math.sin(2*Math.PI*notes[k]*i/RATE)*Math.min(1,lt*20)*Math.exp(-lt*3.2)*0.45;}}s[i]=(short)(Math.max(-1,Math.min(1,v))*26000);}
  return s;}
 static short[] genWave(){int n=(int)(RATE*0.45);short[] s=new short[n];
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.min(1,t*16)*Math.exp(-t*4.5);double v=Math.sin(2*Math.PI*440*i/RATE)*0.55+Math.sin(2*Math.PI*660*i/RATE)*0.25;s[i]=(short)(Math.max(-1,Math.min(1,v*env))*24000);}
  return s;}
 /** One second of a moped-like two-stroke drone, seamless when looped (whole cycles of 100 Hz). */
 static short[] genBuzz(){int n=RATE;short[] s=new short[n];
  for(int i=0;i<n;i++){double ph=(100.0*i/RATE)%1.0;double saw=2*ph-1;double am=0.75+0.25*Math.sin(2*Math.PI*5*i/RATE);double h=Math.sin(2*Math.PI*200*i/RATE)*0.3;s[i]=(short)((saw*0.5+h)*am*9000);}
  return s;}
 static String write(File f,short[] pcm)throws IOException{
  try(DataOutputStream o=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(f)))){
   int data=pcm.length*2;o.writeBytes("RIFF");o.writeInt(Integer.reverseBytes(36+data));o.writeBytes("WAVEfmt ");o.writeInt(Integer.reverseBytes(16));
   o.writeShort(Short.reverseBytes((short)1));o.writeShort(Short.reverseBytes((short)1));o.writeInt(Integer.reverseBytes(RATE));o.writeInt(Integer.reverseBytes(RATE*2));
   o.writeShort(Short.reverseBytes((short)2));o.writeShort(Short.reverseBytes((short)16));o.writeBytes("data");o.writeInt(Integer.reverseBytes(data));
   for(short v:pcm)o.writeShort(Short.reverseBytes(v));
  }
  return f.getAbsolutePath();
 }
}
