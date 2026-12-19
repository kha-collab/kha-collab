package io.github.khacollab.stairs;
import java.io.*;
class Check{
 public static void main(String[] args)throws Exception{
 Model m=new Model(new FileInputStream("www/model.bin"));
 System.out.println("Example "+m.score(new double[]{72,1,24.5,0,0,0,1,0,0,1,0,0,0,0,0,0,4,0}));
 System.out.println("Maximum difference "+m.verify(new DataInputStream(new FileInputStream("check.bin"))));
 }
}
