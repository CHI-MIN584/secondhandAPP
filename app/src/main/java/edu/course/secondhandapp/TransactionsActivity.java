package edu.course.secondhandapp;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import java.util.Calendar;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class TransactionsActivity extends BaseActivity {
    private boolean selling=false;
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_transactions);back();if(b!=null)selling=b.getBoolean("selling");click(R.id.buying,()->{selling=false;refresh();});click(R.id.selling,()->{selling=true;refresh();});}
    @Override protected void onSaveInstanceState(Bundle b){b.putBoolean("selling",selling);super.onSaveInstanceState(b);}
    private void put(View v,int id,String s){((TextView)v.findViewById(id)).setText(s);}
    private void action(LinearLayout box,String label,Runnable r){Button b=new Button(this);b.setText(label);b.setAllCaps(false);b.setTextColor(0xFF175D40);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFFE0EEE5));box.addView(b,new LinearLayout.LayoutParams(-1,-2));b.setOnClickListener(v->r.run());}
    private void change(MarketDb.Order o,String action,String reason){runSafe(()->{db.transition(uid,o.id,action,reason);toast("交易狀態已更新");refresh();});}
    private void ship(MarketDb.Order o){
        // The seller estimates arrival; this is not a carrier tracking service.
        Calendar estimate=Calendar.getInstance();
        estimate.add(Calendar.DAY_OF_MONTH,3);
        DatePickerDialog datePicker=new DatePickerDialog(this,(view,year,month,day)->{
            estimate.set(Calendar.YEAR,year);estimate.set(Calendar.MONTH,month);estimate.set(Calendar.DAY_OF_MONTH,day);
            TimePickerDialog timePicker=new TimePickerDialog(this,(timeView,hour,minute)->{
                estimate.set(Calendar.HOUR_OF_DAY,hour);estimate.set(Calendar.MINUTE,minute);
                estimate.set(Calendar.SECOND,0);estimate.set(Calendar.MILLISECOND,0);
                long eta=estimate.getTimeInMillis();
                if(eta<=System.currentTimeMillis()){error("預計送達時間必須晚於目前時間，請重新選擇");return;}
                ask("確認已出貨？\n預計送達："+dateTime(eta)+"\n出貨時間將記錄確認當下的時間。",()->{
                    db.transition(uid,o.id,"ship","",eta);
                    toast("已記錄出貨及預計送達時間");refresh();
                });
            },estimate.get(Calendar.HOUR_OF_DAY),estimate.get(Calendar.MINUTE),true);
            timePicker.setTitle("選擇預計送達時間");timePicker.show();
        },estimate.get(Calendar.YEAR),estimate.get(Calendar.MONTH),estimate.get(Calendar.DAY_OF_MONTH));
        datePicker.setTitle("選擇預計送達日期");
        datePicker.getDatePicker().setMinDate(System.currentTimeMillis());
        datePicker.show();
    }
    private void payment(MarketDb.Order o){new AlertDialog.Builder(this).setTitle("模擬付款").setMessage("金額："+money(o.price)+"\n本操作不會扣款。可選擇模擬成功或失敗。")
        .setPositiveButton("付款成功",(d,w)->change(o,"pay",""))
        .setNeutralButton("付款失敗",(d,w)->error("模擬付款失敗，訂單仍為待付款，可重試或取消。"))
        .setNegativeButton("返回",null).show();}
    private void dispute(MarketDb.Order o){EditText input=new EditText(this);input.setHint("請輸入商品爭議原因");new AlertDialog.Builder(this).setTitle("提出爭議").setMessage("提出後將暫停交易及模擬撥款。").setView(input).setNegativeButton("取消",null).setPositiveButton("送出",(d,w)->change(o,"dispute",input.getText().toString().trim())).show();}
    private void refresh(){LinearLayout orders=findViewById(R.id.orders);if(orders==null)return;orders.removeAllViews();Button b=findViewById(R.id.buying),s=findViewById(R.id.selling);b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(selling?0xFFE0EEE5:0xFF20835B));b.setTextColor(selling?0xFF175D40:0xFFFFFFFF);s.setBackgroundTintList(android.content.res.ColorStateList.valueOf(selling?0xFF20835B:0xFFE0EEE5));s.setTextColor(selling?0xFFFFFFFF:0xFF175D40);
        List<MarketDb.Order> list=db.orders(uid,selling);TextView empty=findViewById(R.id.empty);empty.setText(selling?"目前沒有出售交易":"目前沒有購買交易");empty.setVisibility(list.isEmpty()?View.VISIBLE:View.GONE);SimpleDateFormat fmt=new SimpleDateFormat("yyyy/MM/dd HH:mm",Locale.TAIWAN);
        for(MarketDb.Order o:list){View card=getLayoutInflater().inflate(R.layout.item_order,orders,false);orders.addView(card);put(card,R.id.title,o.title);put(card,R.id.summary,money(o.price)+"  ·  訂單 #"+o.id+"\n"+(selling?"買家：":"賣家：")+o.other+"\n"+fmt.format(new Date(o.createdAt)));put(card,R.id.status,"交易狀態："+MarketDb.status(o.status));put(card,R.id.payment,"模擬款項："+MarketDb.status(o.paymentStatus));
            boolean shippedState=o.status.equals("shipped")||o.status.equals("completed")||o.status.equals("disputed");
            put(card,R.id.shipping_info,"出貨時間："+(o.shippedAt>0?dateTime(o.shippedAt):shippedState?"舊版訂單未記錄":"尚未出貨")+
                "\n預計送達："+(o.estimatedDeliveryAt>0?dateTime(o.estimatedDeliveryAt)+"（賣家預估）":shippedState?"舊版訂單未記錄":"尚未設定"));put(card,R.id.reason,o.reason.isEmpty()?"":"爭議原因："+o.reason);card.findViewById(R.id.reason).setVisibility(o.reason.isEmpty()?View.GONE:View.VISIBLE);LinearLayout actions=card.findViewById(R.id.actions);
            if(!selling){if(o.status.equals("pending"))action(actions,"立即付款（模擬）",()->payment(o));if(o.status.equals("pending")||o.status.equals("paid"))action(actions,"取消訂單",()->ask(o.status.equals("paid")?"取消並模擬退款？商品若已到期將自動下架。":"取消訂單？商品若已到期將自動下架。",()->change(o,"cancel","")));if(o.status.equals("shipped")){action(actions,"確認收貨",()->ask("確認商品符合約定並模擬撥款？",()->change(o,"receive","")));action(actions,"提出爭議",()->dispute(o));}}
            else if(o.status.equals("paid"))action(actions,"確認出貨／設定預計送達",()->ship(o));
        }
    }
    @Override protected void onResume(){super.onResume();refresh();}
}
