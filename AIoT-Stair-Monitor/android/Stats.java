package io.github.khacollab.stairs;
import java.util.*;
class Stats {
 int up,down,count;
 double total;
 void add(String direction,Double score){
  if(direction.equals("Ascent"))up++;else down++;
  if(score!=null&&score>=0&&score<=100){total+=score;count++;}
 }
 String result(){return up+" up · "+down+" down · "+(count==0?"—":String.format(Locale.US,"%.1f%% (%d scored)",total/count,count));}
 static long start(long time,int period){
  Calendar c=Calendar.getInstance();c.setTimeInMillis(time);
  c.set(Calendar.HOUR_OF_DAY,0);c.set(Calendar.MINUTE,0);c.set(Calendar.SECOND,0);c.set(Calendar.MILLISECOND,0);
  if(period==0)c.add(Calendar.DATE,-((c.get(Calendar.DAY_OF_WEEK)+5)%7));
  if(period==1)c.set(Calendar.DAY_OF_MONTH,1);
  if(period==2)c.set(Calendar.DAY_OF_YEAR,1);
  return c.getTimeInMillis();
 }
}
