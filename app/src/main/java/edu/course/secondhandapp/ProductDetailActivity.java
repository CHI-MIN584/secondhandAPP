package edu.course.secondhandapp;
import android.os.Bundle;
import android.widget.*;
public class ProductDetailActivity extends BaseActivity {
    private long id;private MarketDb.Product p;
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_product_detail);back();id=getIntent().getLongExtra("productId",-1);click(R.id.favorite,()->runSafe(()->{db.toggleFavorite(uid,id);refresh();}));click(R.id.buy,()->ask("建立待付款訂單？本交易僅供離線模擬。",()->{try{db.buy(uid,id);}catch(RuntimeException e){refresh();throw e;}toast("訂單已建立");page(TransactionsActivity.class);finish();}));}
    private void refresh(){p=db.product(id);if(p==null){toast("商品不存在");finish();return;}text(R.id.title,p.title);text(R.id.price,money(p.price));text(R.id.meta,"分類："+p.category+"　成色："+p.condition);text(R.id.description,"商品描述\n"+p.description);text(R.id.seller,"賣家："+p.seller);text(R.id.status,"商品狀態："+MarketDb.productStatus(p)+"\n上架期限："+dateTime(p.expiresAt));photo(findViewById(R.id.photo),p.imagePath);text(R.id.favorite,db.isFavorite(uid,id)?"♥ 移除收藏":"♡ 加入收藏");Button buy=findViewById(R.id.buy);buy.setEnabled(p.status.equals("available")&&p.sellerId!=uid);buy.setText(p.sellerId==uid?"自己的商品":p.status.equals("available")?"立即購買":MarketDb.productStatus(p)+"（不可購買）");}
    @Override protected void onListingsExpired(){if(findViewById(R.id.buy)!=null)refresh();}
    @Override protected void onResume(){super.onResume();if(findViewById(R.id.buy)!=null)refresh();}
}
