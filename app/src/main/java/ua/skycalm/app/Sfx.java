package ua.skycalm.app;
import android.content.Context;
import android.media.AudioAttributes;
import android.media.SoundPool;
import java.io.*;
import java.util.Random;

/**
 * Game sounds synthesised in code (no audio files in the APK): a gun shot, an explosion, a SAM launch and a looping
 * two-stroke drone buzz. Written once as small WAV files into the app cache and played through SoundPool.
 */
final class Sfx {
 static final int RATE=22050;
 private SoundPool pool;private int shot,boom,sam,buzz,buzzStream;private boolean ready;
 Sfx(Context c){
  try{
   pool=new SoundPool.Builder().setMaxStreams(8).setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()).build();
   File dir=new File(c.getCacheDir(),"sfx");dir.mkdirs();
   shot=pool.load(write(new File(dir,"shot.wav"),genShot()),1);boom=pool.load(write(new File(dir,"boom.wav"),genBoom()),1);
   sam=pool.load(write(new File(dir,"sam.wav"),genSam()),1);buzz=pool.load(write(new File(dir,"buzz.wav"),genBuzz()),1);
   pool.setOnLoadCompleteListener((p,id,status)->{if(id==buzz)ready=true;});
  }catch(Exception e){pool=null;}
 }
 void shot(){if(pool!=null)pool.play(shot,0.35f,0.35f,1,0,0.95f+(float)Math.random()*0.1f);}
 void boom(float vol){if(pool!=null)pool.play(boom,vol,vol,2,0,0.9f+(float)Math.random()*0.2f);}
 void sam(){if(pool!=null)pool.play(sam,0.6f,0.6f,2,0,1f);}
 /** Buzz loudness follows the number of drones in the sky; 0 stops it. */
 void buzz(float vol){
  if(pool==null||!ready)return;
  if(vol<=0){if(buzzStream!=0){pool.stop(buzzStream);buzzStream=0;}return;}
  if(buzzStream==0)buzzStream=pool.play(buzz,vol,vol,0,-1,1f);else pool.setVolume(buzzStream,vol,vol);
 }
 void stopAll(){buzz(0);if(pool!=null)pool.autoPause();}
 void resume(){if(pool!=null)pool.autoResume();}
 void release(){if(pool!=null){pool.release();pool=null;}}

 static short[] genShot(){int n=RATE/12;short[] s=new short[n];Random r=new Random(1);double lp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.exp(-t*9);lp=lp*0.55+(r.nextDouble()*2-1)*0.45;double thump=Math.sin(2*Math.PI*90*i/RATE)*Math.exp(-t*14);s[i]=(short)(Math.max(-1,Math.min(1,(lp*0.8+thump*0.6)*env))*30000);}
  return s;}
 static short[] genBoom(){int n=(int)(RATE*0.9);short[] s=new short[n];Random r=new Random(2);double lp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.exp(-t*4.5)*(i<200?i/200.0:1);lp=lp*0.93+(r.nextDouble()*2-1)*0.07;double low=Math.sin(2*Math.PI*48*i/RATE)*Math.exp(-t*6);s[i]=(short)(Math.max(-1,Math.min(1,(lp*4.5+low*0.7)*env))*30000);}
  return s;}
 static short[] genSam(){int n=(int)(RATE*0.7);short[] s=new short[n];Random r=new Random(3);double lp=0;
  for(int i=0;i<n;i++){double t=(double)i/n,env=Math.min(1,t*12)*Math.exp(-t*2.5);lp=lp*0.7+(r.nextDouble()*2-1)*0.3;double whistle=Math.sin(2*Math.PI*(600+900*t)*i/RATE)*0.15;s[i]=(short)(Math.max(-1,Math.min(1,(lp*0.9+whistle)*env))*26000);}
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
