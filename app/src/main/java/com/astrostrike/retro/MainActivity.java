package com.astrostrike.retro;
import android.app.Activity; import android.content.Context; import android.content.SharedPreferences;
import android.graphics.*; import android.media.AudioManager; import android.media.ToneGenerator;
import android.os.Bundle; import android.os.Vibrator; import android.view.*; import java.util.*;

public class MainActivity extends Activity {
  Game g;
  protected void onCreate(Bundle b){ super.onCreate(b); getWindow().addFlags(128); g=new Game(this); setContentView(g); g.requestFocus(); }
  protected void onResume(){ super.onResume(); g.on=true; g.postInvalidate(); }
  protected void onPause(){ super.onPause(); g.on=false; if(g.state==1) g.state=2; }
  public void onWindowFocusChanged(boolean f){ if(f) getWindow().getDecorView().setSystemUiVisibility(0x1706); }
  public boolean dispatchKeyEvent(KeyEvent e){ return g.key(e) || super.dispatchKeyEvent(e); }
  public boolean dispatchGenericMotionEvent(MotionEvent e){ return g.stick(e) || super.dispatchGenericMotionEvent(e); }

  static class O { float x,y,vx,vy,r,base,t; int hp,kind,cool; O(float x,float y,float vx,float vy,float r){this.x=x;this.y=y;this.vx=vx;this.vy=vy;this.r=r;base=y;} }

  static class Game extends View {
    static final int W=320,H=160,DARK=0xFF1A2312,LCD=0xFF96A989;
    final Paint p=new Paint(); final Random rnd=new Random(); final SharedPreferences sp; final Vibrator vib; ToneGenerator tg;
    final List<O> shots=new ArrayList<O>(), bad=new ArrayList<O>(), foes=new ArrayList<O>(), ups=new ArrayList<O>();
    boolean on=true; int state=0; // 0 menu, 1 juego, 2 pausa, 3 fin
    int level,score,lives,bombs,kills,frame,safe,cool,power,banner,bossHp,bossMax; boolean boss,won;
    float x,y,bx,by,bv,px,py,ax,ay,hx,hy; int drag=-1; boolean up,down,left,right,fire,touching;
    final String[] NAMES={"Vigia","Medusa de hierro","Taladro","Colmena","Arana de acero","Centinela","Corona solar"};

    Game(Context c){ super(c); setFocusable(true); setFocusableInTouchMode(true);
      sp=c.getSharedPreferences("astro",0); vib=(Vibrator)c.getSystemService(Context.VIBRATOR_SERVICE);
      try{tg=new ToneGenerator(AudioManager.STREAM_MUSIC,50);}catch(Exception e){}
      p.setTypeface(Typeface.create(Typeface.MONOSPACE,Typeface.BOLD)); }
    void beep(int t,int ms){ if(tg!=null) tg.startTone(t,ms); }
    void start(){ level=1;score=0;lives=3;bombs=3;power=0;won=false;x=30;y=H/2;shots.clear();ups.clear();stage();state=1; }
    void stage(){ kills=0;boss=false;safe=90;banner=100;foes.clear();bad.clear(); }
    void end(boolean w){ won=w;state=3; if(score>sp.getInt("best",0)) sp.edit().putInt("best",score).apply(); }
    void hurt(){ if(safe>0)return; lives--;safe=100;power=0; beep(ToneGenerator.TONE_PROP_NACK,150); if(vib!=null)vib.vibrate(80); if(lives<=0)end(false); }
    void enemy(float ex,float ey,float vx,float vy){ bad.add(new O(ex,ey,vx,vy,2)); }
    void aim(float ex,float ey,float s){ float dx=x-ex,dy=y-ey,d=Math.max(1,(float)Math.hypot(dx,dy)); enemy(ex,ey,dx/d*s,dy/d*s); }

    void bomb(){ if(state!=1||bombs<=0)return; bombs--; bad.clear(); beep(ToneGenerator.TONE_PROP_BEEP2,200);
      for(O f:foes){ f.hp=0; score+=50; kills++; } foes.clear(); if(boss){bossHp-=40;} }

    void step(){
      frame++; if(safe>0)safe--; if(banner>0)banner--; if(cool>0)cool--;
      float dx=(right?1:0)-(left?1:0)+ax+hx, dy=(down?1:0)-(up?1:0)+ay+hy;
      x=Math.max(8,Math.min(W-40,x+Math.max(-1,Math.min(1,dx))*2.6f)); y=Math.max(20,Math.min(H-8,y+Math.max(-1,Math.min(1,dy))*2.6f));
      if((fire||touching)&&cool==0){ cool=power>1?7:11; shots.add(new O(x+8,y,6,0,2));
        if(power>0){ shots.add(new O(x+4,y-4,6,-.6f,2)); shots.add(new O(x+4,y+4,6,.6f,2)); } beep(ToneGenerator.TONE_DTMF_D,20); }
      if(!boss){
        if(kills>=10+level*3){ boss=true; bx=W+10; by=H/2; bv=.6f+level*.12f; bossMax=bossHp=30+level*22; banner=100; }
        else if(frame%Math.max(20,52-level*5)==0){ int k=(level+rnd.nextInt(3))%4;
          O f=new O(W+8,28+rnd.nextInt(H-48),-(1+level*.18f+(k==2?.8f:0)),0,7); f.kind=k; f.hp=1+level/3; f.cool=40+rnd.nextInt(80); foes.add(f); }
      }
      for(Iterator<O> i=foes.iterator();i.hasNext();){ O f=i.next(); f.t+=.06f; f.x+=f.vx;
        if(f.kind==1) f.y=f.base+(float)Math.sin(f.t)*18; if(f.kind==3) f.y+=Math.signum(y-f.y)*.4f;
        if(f.kind!=2 && --f.cool<=0 && f.x>x+40){ f.cool=120-level*8; aim(f.x,f.y,1.6f+level*.15f); }
        if(Math.hypot(f.x-x,f.y-y)<f.r+5){ i.remove(); hurt(); continue; } if(f.x<-10)i.remove(); }
      if(boss){
        if(bx>W-42) bx-=1; else { by+=bv; if(by<42||by>H-28) bv=-bv; boolean t=frame%Math.max(30,70-level*5)==0; float s=1.8f+level*.12f;
          if(level==1&&t) enemy(bx-20,by,-s,0);
          if(level==2&&t) for(int k=-1;k<=1;k++) enemy(bx-20,by,-s,k*.5f);
          if(level==3&&t){ enemy(bx-20,by-12,-s*1.5f,0); enemy(bx-20,by+12,-s*1.5f,0); }
          if(level==4&&t){ O f=new O(bx-20,by,-2.2f,0,7); f.kind=3; f.hp=2; f.cool=60; foes.add(f); aim(bx-20,by,s); }
          if(level==5&&t) for(int k=-2;k<=2;k++) enemy(bx-20,by,-s,k*.55f);
          if(level==6&&frame%14==0&&frame%140<90) aim(bx-20,by,s);
          if(level==7&&t){ int gap=rnd.nextInt(6); for(int k=0;k<8;k++) if(k!=gap&&k!=gap+1) enemy(bx-20,24+k*17,-1.6f,0); } }
        if(Math.abs(x-bx)<22&&Math.abs(y-by)<22) hurt();
      }
      for(Iterator<O> i=shots.iterator();i.hasNext();){ O s=i.next(); s.x+=s.vx; s.y+=s.vy; boolean gone=s.x>W;
        for(Iterator<O> j=foes.iterator();j.hasNext();){ O f=j.next(); if(Math.hypot(f.x-s.x,f.y-s.y)<f.r+2){ gone=true;
            if(--f.hp<=0){ j.remove(); kills++; score+=100; beep(ToneGenerator.TONE_PROP_BEEP,40);
              if(rnd.nextInt(8)==0){ O u=new O(f.x,f.y,-1,0,5); u.kind=rnd.nextInt(3); ups.add(u);} } break; } }
        if(!gone&&boss&&Math.abs(s.x-bx)<18&&Math.abs(s.y-by)<20){ gone=true; bossHp--; }
        if(gone)i.remove(); }
      for(Iterator<O> i=bad.iterator();i.hasNext();){ O b=i.next(); b.x+=b.vx; b.y+=b.vy;
        if(Math.hypot(b.x-x,b.y-y)<6){ i.remove(); hurt(); } else if(b.x<0||b.x>W||b.y<14||b.y>H) i.remove(); }
      for(Iterator<O> i=ups.iterator();i.hasNext();){ O u=i.next(); u.x+=u.vx;
        if(Math.hypot(u.x-x,u.y-y)<12){ if(u.kind==0)power++; else if(u.kind==1)lives=Math.min(6,lives+1); else bombs=Math.min(9,bombs+1); beep(ToneGenerator.TONE_PROP_ACK,120); i.remove(); }
        else if(u.x<0)i.remove(); }
      if(boss&&bossHp<=0&&state==1){ score+=1000*level; if(vib!=null)vib.vibrate(200); if(level==7) end(true); else { level++; bombs++; stage(); } }
    }

    final List<float[]> fx=new ArrayList<float[]>(); List<O> prev=new ArrayList<O>(); boolean hadBoss; int tick,lastLevel=1;
    final int[][] SKY={{0xFF050B2E,0xFF23105A},{0xFF031A26,0xFF0B5563},{0xFF1C0B05,0xFF7A2E0E},{0xFF07190A,0xFF1F5C2A},{0xFF160720,0xFF5B1465},{0xFF02040A,0xFF16324F},{0xFF2A0505,0xFFB3470F}};
    final String[] SHIP={"..CC............",".CCCC...........","OWWWWWWBB.......","OOWWWWWBBBBWWW..","YOWWWWWWWWWWWWWW","OOWWWWWWWWWWW...",".CCCC..WW.......","..CC............"};
    final String[][] FOE={
      {"....MM....","..MMMMMM..",".MMWWMMMM.","MMWKKWMMMM",".MMWWMMMM.","..MMMMMM..","....MM...."},
      {"...GGGG...",".GGGGGGGG.","GGKGGGGKGG","GGGGGGGGGG",".G.G..G.G.","G..G..G..G","...G..G..."},
      {"......OOO.","...OOOOOOO","YOOOOWWOO.","RYOOOOOOOO","...OOOOOO.","......OOO."},
      {"R........R","RR.PPPP.RR",".RPPYYPPR.","..PPYYPP..",".RPPPPPPR.","RR......RR"}};
    static int col(char c){ switch(c){ case 'W':return 0xFFE8F1FF; case 'B':return 0xFF3BA7FF; case 'C':return 0xFF25D9C8; case 'O':return 0xFFFF8A1F; case 'Y':return 0xFFFFE45C;
      case 'M':return 0xFFD94BE0; case 'K':return 0xFF120818; case 'G':return 0xFF52E06B; case 'R':return 0xFFFF4057; default:return 0xFF8E6BFF; } }
    void box(Canvas c,float a,float b,float w,float h){ c.drawRect(a,b,a+w,b+h,p); }
    void text(Canvas c,String t,float tx,float ty,float size){ p.setTextAlign(Paint.Align.CENTER); p.setTextSize(size); int k=p.getColor(); p.setColor(0xCC000000); c.drawText(t,tx+1,ty+1,p); p.setColor(k); c.drawText(t,tx,ty,p); }
    void dot(Canvas c,float a,float b,float r,int color){ p.setColor(color); c.drawCircle(a,b,r,p); }
    void glow(Canvas c,float a,float b,float r,int color){ int rgb=color&0xFFFFFF; dot(c,a,b,r*1.9f,0x22000000|rgb); dot(c,a,b,r*1.35f,0x44000000|rgb); dot(c,a,b,r,color); }
    void sprite(Canvas c,String[] m,float cx,float cy,float u){ float l=cx-m[0].length()*u/2, t=cy-m.length*u/2;
      for(int j=0;j<m.length;j++) for(int i=0;i<m[j].length();i++){ char ch=m[j].charAt(i); if(ch!='.'){ p.setColor(col(ch)); box(c,l+i*u,t+j*u,u+.05f,u+.05f);} } }
    void burst(float a,float b,int n){ for(int i=0;i<n;i++){ double g=rnd.nextDouble()*6.283; float v=.4f+rnd.nextFloat()*2.4f; fx.add(new float[]{a,b,(float)Math.cos(g)*v,(float)Math.sin(g)*v,18+rnd.nextInt(18)}); } }

    void background(Canvas c){ int[] k=SKY[(state==0?0:level-1)%7];
      p.setShader(new LinearGradient(0,0,0,H,k[0],k[1],Shader.TileMode.CLAMP)); box(c,0,0,W,H); p.setShader(null);
      float px0=((420-tick*.12f)%460+460)%460-60; glow(c,px0,48,24,(k[1]&0xFFFFFF)|0x99000000); dot(c,px0-7,42,17,0x33FFFFFF);
      for(int i=0;i<70;i++){ int layer=1+i%3; float sx=((i*97-tick*layer*.45f)%W+W)%W; p.setColor(layer==3?0xFFFFFFFF:layer==2?0xAAFFFFFF:0x66FFFFFF); box(c,sx,(i*53)%H,layer*.6f,layer*.6f); }
      for(int layer=1;layer<=2;layer++){ Path m=new Path(); m.moveTo(0,H); float off=tick*layer*.35f; int first=(int)(off/32);
        for(int i=first;i<=first+11;i++) m.lineTo(i*32-off,H-(layer==1?30:14)-((i*(layer*37+11))%17));
        m.lineTo(W+40,H); m.close(); p.setColor(layer==1?0x66000000:0xAA000000); c.drawPath(m,p); } }

    void drawBoss(Canvas c){ int[] cs={0xFF3BA7FF,0xFF52E06B,0xFFFF8A1F,0xFFFFE45C,0xFFD94BE0,0xFF25D9C8,0xFFFF4057}; int k=cs[level-1];
      int arms=3+level; for(int i=0;i<arms;i++){ double g=frame*.02*(level%2==0?1:-1)+i*6.283/arms; float ex=bx+(float)Math.cos(g)*24, ey=by+(float)Math.sin(g)*24;
        p.setColor(0xFF6B7488); p.setStrokeWidth(3); c.drawLine(bx,by,ex,ey,p); glow(c,ex,ey,3,k); }
      p.setShader(new RadialGradient(bx-6,by-6,28,0xFFDDE6F5,0xFF2A3044,Shader.TileMode.CLAMP)); c.drawCircle(bx,by,18,p); p.setShader(null);
      glow(c,bx-5,by,6+(float)Math.sin(frame*.15f),k); dot(c,bx-7,by,2.5f,0xFFFFFFFF); }

    protected void onDraw(Canvas c){
      if(state==1){ step(); tick++; }
      if(state==1||state==3){ for(O f:prev) if(f.hp<=0&&!foes.contains(f)) burst(f.x,f.y,22);
        if(hadBoss&&!boss&&(level!=lastLevel||won)) burst(bx,by,90); }
      prev=new ArrayList<O>(foes); hadBoss=boss; lastLevel=level;
      float s=Math.min(getWidth()/(float)W,getHeight()/(float)H);
      c.drawColor(0xFF000000); c.save(); c.translate((getWidth()-W*s)/2,(getHeight()-H*s)/2); c.scale(s,s); c.clipRect(0,0,W,H);
      p.setAntiAlias(true); background(c);
      if(state==0){ p.setColor(0xFFFFE45C); text(c,"ASTRO STRIKE",W/2,52,30); sprite(c,SHIP,W/2,82,2.5f); p.setColor(0xFFFFFFFF); text(c,"Pulsa X / A o toca para jugar",W/2,118,11); text(c,"Record: "+sp.getInt("best",0),W/2,136,11); }
      else {
        if(safe%8<4){ glow(c,x-10,y,2+(tick%4),0xFFFF8A1F); sprite(c,SHIP,x,y,1.2f); }
        for(O f:foes) sprite(c,FOE[f.kind],f.x,f.y,1.6f);
        if(boss) drawBoss(c);
        for(O o:shots){ p.setColor(0x6625D9C8); box(c,o.x-9,o.y-2,12,4); p.setColor(0xFFE8FFFF); box(c,o.x-4,o.y-1,8,2); }
        for(O o:bad) glow(c,o.x,o.y,2.5f,0xFFFF4057);
        for(O u:ups){ glow(c,u.x,u.y,6,u.kind==0?0xFF3BA7FF:u.kind==1?0xFF52E06B:0xFFFF8A1F); p.setColor(0xFFFFFFFF); text(c,u.kind==0?"P":u.kind==1?"+":"B",u.x,u.y+3.5f,10); }
        for(Iterator<float[]> it=fx.iterator();it.hasNext();){ float[] q=it.next(); if(state!=2){ q[0]+=q[2]; q[1]+=q[3]; q[4]--; } if(q[4]<=0){it.remove();continue;}
          dot(c,q[0],q[1],q[4]*.09f,q[4]>24?0xFFFFFFFF:q[4]>12?0xFFFFC83D:0xAAFF4A1F); }
        p.setColor(0x88000000); box(c,0,0,W,15); p.setColor(0xFFFFFFFF); text(c,"N"+level+"   VIDA "+lives+"   BOMBA "+bombs+"   "+score,W/2,11,10);
        if(boss){ p.setColor(0x88000000); box(c,60,18,200,4); p.setColor(0xFFFF4057); box(c,60,18,200f*Math.max(0,bossHp)/bossMax,4); }
        p.setColor(0xFFFFE45C); if(banner>0) text(c,boss?NAMES[level-1]:"NIVEL "+level,W/2,50,16);
        if(state==2) text(c,"PAUSA",W/2,85,22);
        if(state==3){ text(c,won?"VICTORIA":"FIN DEL JUEGO",W/2,75,22); text(c,"Pulsa X / A o toca",W/2,100,11); }
        if(state==1){ glow(c,W-22,H-22,14,0x99FF8A1F); p.setColor(0xFFFFFFFF); text(c,"B",W-22,H-17,14); }
      }
      c.restore(); if(on) postInvalidateDelayed(16);
    }

    boolean key(KeyEvent e){ boolean d=e.getAction()==KeyEvent.ACTION_DOWN; boolean first=d&&e.getRepeatCount()==0;
      switch(e.getKeyCode()){
        case 19: up=d; return true; case 20: down=d; return true; case 21: left=d; return true; case 22: right=d; return true;
        case 23: case 96: case 103: case 105: if(first&&(state==0||state==3)) start(); else if(first&&state==2) state=1; fire=d; return true;
        case 97: case 99: case 100: case 102: if(first) bomb(); return true;
        case 108: if(first){ if(state==1) state=2; else if(state==2) state=1; else start(); } return true;
        default: return false; } }
    boolean stick(MotionEvent e){ if((e.getSource()&InputDevice.SOURCE_JOYSTICK)!=InputDevice.SOURCE_JOYSTICK) return false;
      ax=dead(e.getAxisValue(MotionEvent.AXIS_X)); ay=dead(e.getAxisValue(MotionEvent.AXIS_Y));
      hx=e.getAxisValue(MotionEvent.AXIS_HAT_X); hy=e.getAxisValue(MotionEvent.AXIS_HAT_Y); return true; }
    static float dead(float v){ return Math.abs(v)<.25f?0:v; }

    public boolean onTouchEvent(MotionEvent e){ int a=e.getActionMasked(), i=e.getActionIndex();
      float s=Math.min(getWidth()/(float)W,getHeight()/(float)H), ox=(getWidth()-W*s)/2, oy=(getHeight()-H*s)/2;
      if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN){ float tx=(e.getX(i)-ox)/s, ty=(e.getY(i)-oy)/s;
        if(state==0||state==3) start(); else if(state==2) state=1;
        else if(tx>W-44&&ty>H-44) bomb(); else { drag=e.getPointerId(i); px=tx; py=ty; touching=true; } }
      int d=e.findPointerIndex(drag);
      if(a==MotionEvent.ACTION_MOVE&&d>=0){ float tx=(e.getX(d)-ox)/s, ty=(e.getY(d)-oy)/s;
        x=Math.max(8,Math.min(W-40,x+tx-px)); y=Math.max(20,Math.min(H-8,y+ty-py)); px=tx; py=ty; }
      if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_CANCEL||(a==MotionEvent.ACTION_POINTER_UP&&e.getPointerId(i)==drag)){ drag=-1; touching=false; }
      return true; }
  }
}
