package edu.course.secondhandapp;
import android.os.Bundle;
public class ProfileActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_profile);back();MarketDb.User u=db.user(uid);text(R.id.name,u.name);text(R.id.email,u.email);click(R.id.rename,()->runSafe(()->{db.rename(uid,value(R.id.name));toast("暱稱已更新");}));click(R.id.orders,()->page(TransactionsActivity.class));click(R.id.favorites,()->page(FavoritesActivity.class));click(R.id.publish,()->page(PublishActivity.class));click(R.id.logout,()->ask("確定登出並返回登入頁？",this::logout));}
    private void refresh(){if(findViewById(R.id.list)!=null)showProducts(db.mine(uid),"尚未刊登商品。",2,this::refresh);}
    @Override protected void onListingsExpired(){refresh();}
    @Override protected void onResume(){super.onResume();refresh();}
}
