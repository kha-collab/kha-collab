package io.github.khacollab.stairs;
import java.io.*;
import java.util.*;
final class Model {
 static class Node {int k,l,r;double v;boolean missing;}
 Node[][] trees;
 double base,cut;
 Model(InputStream stream)throws IOException{
  try(DataInputStream in=new DataInputStream(new BufferedInputStream(stream))){
   base=in.readDouble();cut=in.readDouble();trees=new Node[in.readInt()][];
   for(int i=0;i<trees.length;i++){
    Node[] tree=trees[i]=new Node[in.readInt()];
    for(int j=0;j<tree.length;j++){
     Node n=tree[j]=new Node();n.k=in.readInt();n.v=in.readDouble();
     if(n.k>=0){n.l=in.readInt();n.r=in.readInt();n.missing=in.readBoolean();}
    }
   }
   verify(in);
  }
 }
 double score(double[] x){
  double s=base;
  for(Node[] t:trees){
   Node n=t[0];
   while(n.k>=0){double v=x[n.k];n=t[(Double.isNaN(v)?n.missing:v<=n.v)?n.l:n.r];}
   s+=n.v;
  }
  return 1/(1+Math.exp(-s));
 }
 double verify(DataInputStream in)throws IOException{
  int count=in.readInt(); double max=0;
  for(int i=0;i<count;i++){
   double[] x=new double[18];for(int j=0;j<18;j++)x[j]=in.readDouble();
   double target=in.readDouble(),actual=score(x);max=Math.max(max,Math.abs(target-actual));
   if(!(max<1e-12)||(target>=cut)!=(actual>=cut))throw new IOException("Model mismatch");
  }
  return max;
 }
 static double[] features(ArrayList<Double> v){
  Collections.sort(v);int n=v.size();double mean=0,var=0;
  for(double x:v)mean+=x/n;
  for(double x:v)var+=(x-mean)*(x-mean)/n;
  double p=.95*(n-1);int a=(int)p;
  return new double[]{Math.sqrt(var),v.get(a)+(p-a)*(v.get((int)Math.ceil(p))-v.get(a))};
 }
 static boolean up(double a,double b,double c,double d){
  return -.08453598-1.0528928*(a-1.07199324)/.06056662+1.13077362*(b-11.89594062)/.23930012-.51426087*(c-.41351793)/.05731992-.37934331*(d-1.25113232)/.17168491>0;
 }
}
