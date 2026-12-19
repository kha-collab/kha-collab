package io.github.khacollab.stairs;
import java.time.*;
class Test{
 public static void main(String[] args){
 java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("Asia/Taipei"));
 long t=Instant.parse("2026-12-19T02:00:00Z").toEpochMilli();
 String[] days={"2026-12-14","2026-12-01","2026-01-01"};
 for(int i=0;i<3;i++)assert Stats.start(t,i)==LocalDate.parse(days[i]).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli();
 Stats s=new Stats();s.add("Ascent",null);assert s.result().contains("—");s.add("Ascent",10.);s.add("Descent",40.);assert s.result().equals("2 up · 1 down · 25.0% (2 scored)");
 System.out.println("PASS");
 }}
