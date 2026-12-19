package io.github.khacollab.stairs;
import java.io.*;
class Replay {
 public static void main(String[] files)throws Exception{
  for(String file:files){
   Pulse p=new Pulse();long movingUntil=0;
   try(BufferedReader br=new BufferedReader(new FileReader(file))){
    br.readLine();String l;
    while((l=br.readLine())!=null){
     String[] r=l.split(",");long ts=Long.parseLong(r[1]);
     if(!r[2].equals("UNO")){
      double m=0;for(int i=3;i<6;i++)m+=Math.pow(Double.parseDouble(r[i]),2);
      if(Pulse.motion(r[2].equals("acc"),Math.sqrt(m)))movingUntil=ts+500000000L;
      continue;
     }
     p.add(Long.parseLong(r[6]),Long.parseLong(r[7]),Integer.parseInt(r[8]),Integer.parseInt(r[9]),ts<movingUntil);
     if(r.length>=14&&(!r[13].equals(p.state)||!r[12].equals(p.bpm==0?"":""+p.bpm)))throw new AssertionError(l);
    }
   }
   System.out.println(file+" "+p.accepted+" "+p.summary()+" end="+p.state);
  }
 }
}
