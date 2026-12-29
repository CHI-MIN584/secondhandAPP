package edu.course.secondhandapp;
import android.content.Intent;
import android.os.Bundle;
import androidx.activity.OnBackPressedCallback;
public class HomeActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_home);click(R.id.search,()->startActivity(new Intent(this,SearchActivity.class).putExtra("keyword",value(R.id.keyword))));click(R.id.category,()->page(CategoryActivity.class));click(R.id.publish,()->page(PublishActivity.class));click(R.id.favorites,()->page(FavoritesActivity.class));click(R.id.orders,()->page(TransactionsActivity.class));click(R.id.profile,()->page(ProfileActivity.class));getOnBackPressedDispatcher().addCallback(this,new OnBackPressedCallback(true){@Override public void handleOnBackPressed(){ask("確定離開 APP？",()->finishAffinity());}});}
    private void refresh(){if(uid>0&&findViewById(R.id.list)!=null)showProducts(db.search("","",null,null,0),"目前沒有上架商品，請點選刊登。",0,this::refresh);}
    @Override protected void onListingsExpired(){refresh();}
    @Override protected void onResume(){super.onResume();refresh();}
}
