package edu.course.secondhandapp;
import android.os.Bundle;
public class FavoritesActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_favorites);back();}
    private void refresh(){if(findViewById(R.id.list)!=null)showProducts(db.favorites(uid),"尚未收藏商品，請到首頁瀏覽。",1,this::refresh);}
    @Override protected void onListingsExpired(){refresh();}
    @Override protected void onResume(){super.onResume();refresh();}
}
