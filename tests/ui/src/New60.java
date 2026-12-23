package ua.skycalm.app;
import android.content.*;import android.graphics.*;import android.view.*;import java.io.*;import org.junit.*;import static org.junit.Assert.*;import org.junit.runner.RunWith;import org.robolectric.*;import org.robolectric.annotation.*;
@RunWith(RobolectricTestRunner.class) @Config(sdk=34,qualifiers="w360dp-h740dp-xhdpi") @GraphicsMode(GraphicsMode.Mode.NATIVE) @LooperMode(LooperMode.Mode.PAUSED)
public class New60 {
 static Context c(){return RuntimeEnvironment.getApplication();}
 static String[] langTxt(String lang){
  Repo.prefs(c()).edit().putString("language",lang).apply();
  int[] ids={R.string.feat_game_title,R.string.feat_game_hint,R.string.feat_game_over,R.string.feat_game_score,R.string.feat_game_best,R.string.feat_game_wave,R.string.feat_game_overheat,R.string.feat_game_alert_title,R.string.feat_game_alert_body,R.string.feat_shelter,R.string.feat_game_resume,R.string.feat_game_paused,R.string.feat_game_ew,R.string.feat_game_sam,R.string.feat_game_restart,R.string.feat_game_rate,R.string.feat_game_dmg,R.string.feat_game_tur,R.string.feat_game_asam,R.string.feat_game_ew_upg,R.string.feat_game_hp,R.string.feat_game_max,R.string.feat_game_od,R.string.feat_game_jammed,R.string.feat_game_shield_break,R.string.feat_game_ew_break,R.string.feat_game_crit,R.string.feat_game_gold,R.string.feat_game_deploy,R.string.feat_game_boss,R.string.feat_game_superboss,R.string.feat_game_rush,R.string.feat_game_drop};
  String[] out=new String[ids.length];for(int i=0;i<ids.length;i++)out[i]=L.s(c(),ids[i]);return out;
 }
 static void render(Ppo v,String name)throws Exception{
  int W=656,H=1240; // 328dp x 620dp at 2x (xhdpi) -> exact inner game area on 360dp phone!
  v.measure(View.MeasureSpec.makeMeasureSpec(W,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(H,View.MeasureSpec.EXACTLY));
  v.layout(0,0,W,H);
  Bitmap bmp=Bitmap.createBitmap(W,H,Bitmap.Config.ARGB_8888);
  Canvas canvas=new Canvas(bmp);
  v.state=v.state==Ppo.PAUSED?Ppo.PAUSED:Ppo.PLAY;
  v.last=System.nanoTime();
  v.draw(canvas);
  File dir=new File(Shots.out);dir.mkdirs();
  try(FileOutputStream out=new FileOutputStream(new File(dir,name+".png"))){bmp.compress(Bitmap.CompressFormat.PNG,100,out);}
 }
 @Test public void testResetAndRenders()throws Exception{
  Glass.applyKey("night");
  Ppo ru=new Ppo(c(),()->{},langTxt("ru"));
  ru.measure(View.MeasureSpec.makeMeasureSpec(656,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1240,View.MeasureSpec.EXACTLY));
  ru.layout(0,0,656,1240);
  // Ensure old coins are wiped on start()
  ru.coins=9999;
  ru.start();
  assertEquals("coins must reset to 0 on new game",0,ru.coins);
  // Populate rich night scene with boss bomber, turrets, jammer, supply drop
  ru.wave=5;ru.score=12450;ru.best=18200;ru.coins=640;ru.combo=7;ru.lives=6;ru.maxLives=6;
  ru.lvRate=5;ru.lvDmg=5;ru.lvAuto=5;ru.lvSam=3;ru.lvEw=2;ru.ewCharges=3;ru.samCharge=1f;ru.odCharge=0.72f;
  ru.bossWave=true;ru.waveBanner=2f;ru.nightAmt=1f;ru.jammedByEnemy=true;ru.heat=62;
  ru.drones.clear();
  Ppo.Drone b=new Ppo.Drone();b.type=2;b.boss=true;b.hp=32;b.maxHp=52;b.shield=12;b.maxShield=20;b.x=328;b.y=360;b.vx=24;b.vy=14;ru.drones.add(b);
  Ppo.Drone j=new Ppo.Drone();j.type=5;j.hp=4;j.maxHp=6;j.x=150;j.y=520;j.vx=20;j.vy=18;ru.drones.add(j);
  Ppo.Drone dp=new Ppo.Drone();dp.type=7;dp.hp=2;dp.maxHp=2;dp.x=510;dp.y=500;dp.vx=0;dp.vy=20;ru.drones.add(dp);
  ru.addTelegraph(580,260,4);
  ru.state=Ppo.PLAY;
  render(ru,"p-ppo60-night-boss");

  // Day scene with Superboss carrier (Ukrainian)
  Ppo uk=new Ppo(c(),()->{},langTxt("uk"));
  uk.measure(View.MeasureSpec.makeMeasureSpec(656,View.MeasureSpec.EXACTLY),View.MeasureSpec.makeMeasureSpec(1240,View.MeasureSpec.EXACTLY));
  uk.layout(0,0,656,1240);
  uk.start();
  uk.wave=10;uk.score=42800;uk.best=42800;uk.coins=1250;uk.combo=12;uk.lives=5;uk.maxLives=5;
  uk.lvRate=10;uk.lvDmg=8;uk.lvAuto=5;uk.lvSam=5;uk.lvEw=3;uk.ewCharges=4;uk.samCharge=0.6f;uk.odCharge=1f;
  uk.bossWave=true;uk.waveBanner=0f;uk.nightAmt=0f;
  uk.skyTopR=Ppo.SKY_TOP[2][0];uk.skyTopG=Ppo.SKY_TOP[2][1];uk.skyTopB=Ppo.SKY_TOP[2][2];
  uk.skyBotR=Ppo.SKY_BOT[2][0];uk.skyBotG=Ppo.SKY_BOT[2][1];uk.skyBotB=Ppo.SKY_BOT[2][2];
  uk.drones.clear();
  Ppo.Drone sb=new Ppo.Drone();sb.type=2;sb.boss=true;sb.superBoss=true;sb.hp=110;sb.maxHp=155;sb.shield=42;sb.maxShield=66;sb.bayGlow=0.9f;sb.x=328;sb.y=340;sb.vx=40;sb.vy=0;uk.drones.add(sb);
  uk.state=Ppo.PLAY;
  render(uk,"p-ppo60-day-superboss");

  // Pause overlay
  ru.state=Ppo.PAUSED;
  render(ru,"p-ppo60-pause");

  // Verify turret positions never overlap SAM launcher at 0.85*656 = 557px
  for(int i=0;i<3;i++){float tx=ru.turretX(i);assertTrue("turret "+i+" too close to SAM: "+tx,tx<ru.samX()-40);}
 }
}
