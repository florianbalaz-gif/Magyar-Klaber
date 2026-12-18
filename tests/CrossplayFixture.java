package de.balaz.klaber;
import java.util.*;
public class CrossplayFixture {
 static String json(Object x){
  if(x==null)return "null";
  if(x instanceof Number||x instanceof Boolean)return x.toString();
  if(x instanceof String)return "\""+((String)x).replace("\\","\\\\").replace("\"","\\\"").replace("\n","\\n")+"\"";
  if(x instanceof List<?>){StringJoiner j=new StringJoiner(",","[","]");for(Object a:(List<?>)x)j.add(json(a));return j.toString();}
  if(x instanceof Map<?,?>){StringJoiner j=new StringJoiner(",","{","}");for(Map.Entry<?,?> e:((Map<?,?>)x).entrySet())j.add(json(e.getKey())+":"+json(e.getValue()));return j.toString();}
  throw new IllegalArgumentException();
 }
 public static void main(String[] args){
  boolean[] bots={false,true,true,true};
  for(int i=0;i<104;i++){
   long seed=i<100?i:i==100?(1L<<48)-1:i==101?(1L<<47):i==102?0x123456789abL:0xffeeddccbbaaL;
   OnlineGame g=new OnlineGame(seed,bots);g.automatic();
   List<Object> steps=new ArrayList<>();
   for(int guard=0;guard<100;guard++){
    Map<String,Object> v=g.view(0);Map<String,Object> step=new HashMap<>();step.put("view",v);steps.add(step);
    if(g.ended)break;
    String kind;int value;
    if(Boolean.TRUE.equals(v.get("bidding"))){kind="B";value=Math.min(4,((Number)v.get("bid")).intValue()+1);}
    else if(Boolean.TRUE.equals(v.get("canBella"))){kind="E";value=0;}
    else if(Boolean.TRUE.equals(v.get("canMeld"))){kind="D";value=0;}
    else{kind="P";value=(Integer)((List<?>)v.get("legal")).get(0);}
    step.put("action",Arrays.asList(kind,value));g.action(0,kind,value);g.automatic();
   }
   System.out.println(json(Map.of("seed",seed,"steps",steps)));
  }
 }
}
