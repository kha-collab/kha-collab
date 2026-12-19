package io.github.khacollab.stairs;
import java.util.*;
final class Pulse {
 static boolean motion(boolean acc,double m){return acc?Math.abs(m-9.81)>1.2:m>.3;}
 static final int N=800;
 double[] ir=new double[N], red=new double[N];
 long[] time=new long[N];
 int pos,count,checks;
 long last=-1,us;
 int bpm;
 String state="CONTACT";
 ArrayList<Integer> accepted=new ArrayList<>();
 void clear(String reason){pos=count=bpm=0;state=reason;}
 void add(long id,long t,int a,int b,boolean moving){
  long dt=(t-us)&0xffffffffL;
  if(last!=-1&&(id!=last+1||dt==0||dt>40000))clear("GAP");
  last=id;us=t;
  if(moving){clear("MOTION");return;}
  if(a<1000||b<500||a>=65530||b>=65530){clear("CONTACT");return;}
  ir[pos]=a;red[pos]=b;time[pos]=t;pos=(pos+1)%N;
  count++;
  if(count<N){state="COLLECT";return;}
  if((count-N)%100!=0)return;
  checks++;bpm=0;state="WEAK";
  double fs=(N-1)*1e6/((t-time[pos])&0xffffffffL);
  if(!(fs>95&&fs<105)){clear("GAP");return;}
  double[] x=filter(ir),y=filter(red);
  if(x==null||y==null)return;
  double xy=0,xx=0,yy=0;
  for(int i=0;i<x.length;i++){xy+=x[i]*y[i];xx+=x[i]*x[i];yy+=y[i]*y[i];}
  if(xy<.75*Math.sqrt(xx*yy))return;
  int f=peak(x,fs),g=peak(y,fs);
  if(f==0||g==0||Math.abs(f-g)>4)return;
  bpm=(f+g+1)/2;state="STABLE";accepted.add(bpm);
 }
 // Centered short average minus local baseline, using only data already received.
 double[] filter(double[] ring){
  double[] sums=new double[N+1],out=new double[N-100];
  for(int i=0;i<N;i++)sums[i+1]=sums[i]+ring[(pos+i)%N];
  double rms=0,high=0;
  for(int i=50;i<N-50;i++){
   double v=(sums[i+6]-sums[i-5])/11-(sums[i+51]-sums[i-50])/101;
   out[i-50]=v;rms+=v*v;high=Math.max(high,Math.abs(v));
  }
  rms=Math.sqrt(rms/out.length);
  if(rms<3||rms>.04*sums[N]/N||high>4.5*rms)return null;
  return out;
 }
 // Hann-windowed Goertzel sweep at 1 BPM intervals.
 static int peak(double[] x,double fs){
  double energy=0,best=0;int rate=0;
  for(int i=0;i<x.length;i++){
   x[i]*=.5-.5*Math.cos(2*Math.PI*i/(x.length-1));energy+=x[i]*x[i];
  }
  for(int b=45;b<=180;b++){
   double c=2*Math.cos(2*Math.PI*b/(60*fs)),p=0,q=0;
   for(double v:x){double next=v+c*p-q;q=p;p=next;}
   double power=p*p+q*q-c*p*q;
   if(power>best){best=power;rate=b;}
  }
  return 2*best>.26*x.length*energy?rate:0;
 }
 String summary(){
  if(accepted.isEmpty())return "No accepted pulse windows • 無有效脈搏資料";
  ArrayList<Integer> v=new ArrayList<>(accepted);Collections.sort(v);int n=v.size();
  return "Median 中位數  "+((v.get((n-1)/2)+v.get(n/2))/2.0)+" BPM\n"+v.get(0)+"–"+v.get(n-1)+" BPM   ·   "+n+"/"+checks+" windows 視窗";
 }
}
