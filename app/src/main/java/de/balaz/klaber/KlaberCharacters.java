package de.balaz.klaber;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.widget.*;
import java.util.function.IntConsumer;

/** Stable character IDs shared with the web client. Independent of profile photographs. */
final class KlaberCharacters {
 static final String[] NAMES={"Miklós","Ilona","István","Éva"};
 static int value(Object raw,Object photo){
  if(raw instanceof Number){double n=((Number)raw).doubleValue();if(n>=0&&n<4&&n==Math.floor(n))return (int)n;}
  if(photo instanceof String&&((String)photo).matches("avatar:[0-3]"))return ((String)photo).charAt(7)-'0';
  return 0;
 }
 static int bot(int seat){return new int[]{3,1,2,0}[seat];}
 static int local(Context c){return c.getSharedPreferences("character",0).getInt("selected",0);}
 static void saveLocal(Context c,int i){c.getSharedPreferences("character",0).edit().putInt("selected",i).apply();}
 static void choose(Activity a,int current,IntConsumer chosen){
  LinearLayout box=new LinearLayout(a);box.setOrientation(1);int pad=(int)(12*a.getResources().getDisplayMetrics().density);box.setPadding(pad,pad,pad,pad);
  AlertDialog dialog=new AlertDialog.Builder(a).setTitle("Tischcharakter auswählen").setView(box).setNegativeButton("Abbrechen",null).create();
  for(int row=0;row<2;row++){
   LinearLayout line=new LinearLayout(a);line.setGravity(Gravity.CENTER);box.addView(line,new LinearLayout.LayoutParams(-1,-2));
   for(int col=0;col<2;col++){
    final int i=row*2+col;LinearLayout cell=new LinearLayout(a);cell.setOrientation(1);cell.setGravity(Gravity.CENTER);cell.setPadding(pad/2,pad/2,pad/2,pad/2);
    line.addView(cell,new LinearLayout.LayoutParams(0,-2,1));
    ImageView img=new ImageView(a);img.setImageBitmap(KlaberTableView.avatar(a,i));img.setScaleType(ImageView.ScaleType.CENTER_CROP);int size=(int)(110*a.getResources().getDisplayMetrics().density);cell.addView(img,new LinearLayout.LayoutParams(size,size));
    TextView label=new TextView(a);label.setText(NAMES[i]+(i==current?" ✓":""));label.setGravity(Gravity.CENTER);cell.addView(label);cell.setContentDescription(NAMES[i]);if(i==current)cell.setBackgroundColor(Color.argb(75,193,145,67));
    cell.setOnClickListener(v->{dialog.dismiss();chosen.accept(i);});
   }
  }dialog.show();
 }
}
