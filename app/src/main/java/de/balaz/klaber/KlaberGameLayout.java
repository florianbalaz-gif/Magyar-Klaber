package de.balaz.klaber;

import android.content.Context;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.view.Gravity;
import android.view.View;
import android.view.WindowInsets;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

/** Shared layout and controls for local and online games. */
public final class KlaberGameLayout extends LinearLayout {
 private View table,hand;
 private boolean bidding;
 public KlaberGameLayout(Context context) {
  super(context);
  setOrientation(VERTICAL);
  setBackgroundColor(0xff103c32);
  setPadding(16,24,16,16);
  if(Build.VERSION.SDK_INT>=30)setOnApplyWindowInsetsListener((v,i)->{
   android.graphics.Insets z=i.getInsets(WindowInsets.Type.systemBars()|WindowInsets.Type.displayCutout());
   v.setPadding(16+z.left,24+z.top,16+z.right,16+z.bottom);return i;
  });
 }
 public void addTable(View view) {
  table=view;addView(view,new LayoutParams(-1,KlaberTableView.preferredHeight(getContext())));
 }
 public void addHand(View view) {
  hand=view;addView(view,new LayoutParams(-1,Math.round(230*getResources().getDisplayMetrics().density)));
 }
 public void addBidTable(View view) {
  bidding=true;table=view;addView(view,new LayoutParams(-1,Math.round(220*getResources().getDisplayMetrics().density)));
 }
 public void addBidHand(View view) {
  hand=view;addView(view,new LayoutParams(-1,Math.round(185*getResources().getDisplayMetrics().density)));
 }
 @Override protected void onMeasure(int widthSpec,int heightSpec) {
  if(table!=null&&hand!=null&&MeasureSpec.getMode(heightSpec)==MeasureSpec.EXACTLY) {
   int width=MeasureSpec.getSize(widthSpec), available=MeasureSpec.getSize(heightSpec)-getPaddingTop()-getPaddingBottom();
   int used=0;
   for(int i=0;i<getChildCount();i++){
    View child=getChildAt(i);if(child==table||child==hand||child.getVisibility()==GONE)continue;
    LayoutParams lp=(LayoutParams)child.getLayoutParams();
    child.measure(MeasureSpec.makeMeasureSpec(Math.max(0,width-getPaddingLeft()-getPaddingRight()-lp.leftMargin-lp.rightMargin),MeasureSpec.EXACTLY),
      MeasureSpec.makeMeasureSpec(0,MeasureSpec.UNSPECIFIED));
    used+=child.getMeasuredHeight()+lp.topMargin+lp.bottomMargin;
   }
   int tableHeight=bidding?Math.round(220*getResources().getDisplayMetrics().density):KlaberTableView.preferredHeight(getContext());
   int handHeight=Math.round((bidding?185:230)*getResources().getDisplayMetrics().density);
   float scale=Math.min(1f,Math.max(0,available-used)/(float)(tableHeight+handHeight));
   table.getLayoutParams().height=Math.round(tableHeight*scale);
   hand.getLayoutParams().height=Math.round(handHeight*scale);
  }
  super.onMeasure(widthSpec,heightSpec);
 }
 public static void label(LinearLayout parent,String text) {
  TextView t=new TextView(parent.getContext());t.setText(text);t.setTextColor(0xfff4dfae);
  t.setTextSize(18);t.setGravity(Gravity.CENTER);parent.addView(t);
 }
 public static void button(LinearLayout parent,String text,Runnable action) {
  Button b=new Button(parent.getContext());b.setText(text);b.setAllCaps(false);b.setTextColor(0xfff8e6bd);b.setTextSize(15);
  GradientDrawable bg=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{0xff275b48,0xff163d32});
  bg.setCornerRadius(18);bg.setStroke(2,0xffb89961);b.setBackground(bg);
  LayoutParams lp=new LayoutParams(-1,-2);lp.setMargins(4,5,4,5);parent.addView(b,lp);
  b.setOnClickListener(v->action.run());
 }
}
