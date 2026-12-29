package edu.course.secondhandapp;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.*;
import androidx.activity.ComponentActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.io.File;
import java.util.List;

public abstract class BaseActivity extends ComponentActivity {
    protected MarketDb db; protected long uid=-1;
    private SharedPreferences session;
    private final Handler expiryHandler=new Handler(Looper.getMainLooper());
    private final Runnable expiryCheck=new Runnable(){
        @Override public void run(){
            if(uid>0 && db!=null && db.expireListings()>0)onListingsExpired();
            if(!isFinishing())expiryHandler.postDelayed(this,30_000);
        }
    };
    // Recheck when returning to the foreground and periodically while a page is visible.
    @Override protected void onResume(){super.onResume();if(uid>0 && db!=null){db.expireListings();expiryHandler.postDelayed(expiryCheck,30_000);}}
    @Override protected void onPause(){expiryHandler.removeCallbacks(expiryCheck);super.onPause();}
    protected void onListingsExpired(){}
    protected static String dateTime(long millis){
        return new java.text.SimpleDateFormat("yyyy/MM/dd HH:mm",java.util.Locale.TAIWAN).format(new java.util.Date(millis));
    }
    @Override protected void onCreate(Bundle state){super.onCreate(state);db=new MarketDb(this);session=getSharedPreferences("session",MODE_PRIVATE);uid=session.getLong("userId",-1);}
    protected boolean requireUser(){if(uid>0&&db.user(uid)!=null)return true;logout();return false;}
    protected void loginAs(long id){session.edit().putLong("userId",id).apply();uid=id;Intent i=new Intent(this,HomeActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    protected void logout(){session.edit().clear().apply();uid=-1;Intent i=new Intent(this,LoginActivity.class);i.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TASK);startActivity(i);finish();}
    protected void page(Class<?> cls){startActivity(new Intent(this,cls));}
    protected void detail(long id){startActivity(new Intent(this,ProductDetailActivity.class).putExtra("productId",id));}
    protected void editProduct(long id){startActivity(new Intent(this,PublishActivity.class).putExtra("productId",id));}
    protected void click(int id,Runnable r){findViewById(id).setOnClickListener(v->r.run());}
    protected void back(){click(R.id.back,this::finish);}
    protected String value(int id){return ((EditText)findViewById(id)).getText().toString().trim();}
    protected String password(int id){return ((EditText)findViewById(id)).getText().toString();}
    protected void text(int id,String text){((TextView)findViewById(id)).setText(text);}
    protected void toast(String s){Toast.makeText(this,s,Toast.LENGTH_SHORT).show();}
    protected void error(String s){new AlertDialog.Builder(this).setTitle("操作提示").setMessage(s==null?"操作失敗":s).setPositiveButton("確定",null).show();}
    protected void runSafe(Runnable r){try{r.run();}catch(RuntimeException e){error(e.getMessage());}}
    protected void ask(String message,Runnable yes){new AlertDialog.Builder(this).setTitle("確認操作").setMessage(message).setNegativeButton("取消",null).setPositiveButton("確定",(d,w)->runSafe(yes)).show();}
    protected Spinner spinner(int id,String[] choices){Spinner s=findViewById(id);ArrayAdapter<String>a=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,choices);a.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);s.setAdapter(a);return s;}
    protected static String[] allCategories(){String[] result=new String[MarketDb.CATEGORIES.length+1];result[0]="全部分類";System.arraycopy(MarketDb.CATEGORIES,0,result,1,MarketDb.CATEGORIES.length);return result;}
    protected void showProducts(List<MarketDb.Product> products,String emptyMessage,int mode,Runnable refresh){RecyclerView rv=findViewById(R.id.list);if(rv.getLayoutManager()==null)rv.setLayoutManager(new LinearLayoutManager(this));rv.setAdapter(new ProductAdapter(this,products,mode,refresh));TextView empty=findViewById(R.id.empty);empty.setText(emptyMessage);empty.setVisibility(products.isEmpty()?View.VISIBLE:View.GONE);}
    protected static String money(long price){return String.format(java.util.Locale.TAIWAN,"NT$ %,d",price);}
    protected static void photo(ImageView image,String path){image.setImageResource(R.drawable.placeholder);if(path==null||path.isEmpty()||!new File(path).isFile())return;BitmapFactory.Options opt=new BitmapFactory.Options();opt.inJustDecodeBounds=true;BitmapFactory.decodeFile(path,opt);int sample=1;while(opt.outWidth/sample>1200||opt.outHeight/sample>1200)sample*=2;opt.inSampleSize=sample;opt.inJustDecodeBounds=false;android.graphics.Bitmap b=BitmapFactory.decodeFile(path,opt);if(b!=null)image.setImageBitmap(b);}
    @Override protected void onDestroy(){expiryHandler.removeCallbacks(expiryCheck);super.onDestroy();if(db!=null)db.close();}
}
