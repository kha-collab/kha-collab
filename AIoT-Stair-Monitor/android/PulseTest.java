package io.github.khacollab.stairs;
class PulseTest {
 public static void main(String[] args){
  for(int rate:new int[]{55,72,93,120,150}){
   Pulse p=new Pulse();
   for(int i=0;i<1000;i++){
    double wave=Math.sin(2*Math.PI*i*rate/6000.);
    p.add(i,i*10000,9000+(int)(50*wave),13500+(int)(35*wave),false);
   }
   assert p.bpm==rate:rate+" vs "+p.bpm;
   p.add(1001,10010000,9000,13500,false);assert p.bpm==0;
   p.add(1002,10020000,9000,13500,true);assert p.state.equals("MOTION");
   p.add(1003,10030000,10,15,false);assert p.state.equals("CONTACT");
  }
  System.out.println("Synthetic pulse checks passed");
 }
}
