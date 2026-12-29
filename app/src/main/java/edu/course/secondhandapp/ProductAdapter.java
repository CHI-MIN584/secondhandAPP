package edu.course.secondhandapp;
import android.view.*;
import android.widget.*;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

public class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.Holder> {
    private final BaseActivity activity; private final List<MarketDb.Product> data;private final int mode;private final Runnable refresh;
    // 0: browse, 1: favorites, 2: personal listings
    public ProductAdapter(BaseActivity a,List<MarketDb.Product> data,int mode,Runnable refresh){activity=a;this.data=data;this.mode=mode;this.refresh=refresh;}
    static class Holder extends RecyclerView.ViewHolder {TextView title,price,meta;ImageView photo;Button action;Holder(View v){super(v);title=v.findViewById(R.id.title);price=v.findViewById(R.id.price);meta=v.findViewById(R.id.meta);photo=v.findViewById(R.id.photo);action=v.findViewById(R.id.action);}}
    @Override public Holder onCreateViewHolder(ViewGroup parent,int type){return new Holder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_product,parent,false));}
    @Override public int getItemCount(){return data.size();}
    @Override public void onBindViewHolder(Holder h,int position){MarketDb.Product p=data.get(position);h.title.setText(p.title);h.price.setText(BaseActivity.money(p.price));h.meta.setText(p.category+" · "+p.condition+" · "+MarketDb.productStatus(p)+"\n上架期限："+BaseActivity.dateTime(p.expiresAt));BaseActivity.photo(h.photo,p.imagePath);h.itemView.setOnClickListener(v->activity.detail(p.id));h.action.setVisibility(View.VISIBLE);h.action.setOnClickListener(null);
        if(mode==1){h.action.setText("移除收藏");h.action.setOnClickListener(v->activity.runSafe(()->{activity.db.removeFavorite(activity.uid,p.id);refresh.run();}));}
        else if(mode==2){h.action.setText("管理商品");h.action.setOnClickListener(v->{if(!p.status.equals("available")&&!p.status.equals("withdrawn")){activity.error("保留中或已售出的商品不能修改");return;}boolean up=p.status.equals("withdrawn");String[] opts={"編輯商品",up?"重新上架":"下架商品"};new android.app.AlertDialog.Builder(activity).setTitle(p.title).setItems(opts,(d,which)->{if(which==0)activity.editProduct(p.id);else activity.ask(up?"重新上架並重新計算 30 天期限？":"下架商品？",()->{activity.db.listing(activity.uid,p.id,up);refresh.run();});}).show();});}
        else {h.action.setText(activity.db.isFavorite(activity.uid,p.id)?"♥ 已收藏":"♡ 收藏");h.action.setOnClickListener(v->activity.runSafe(()->{activity.db.toggleFavorite(activity.uid,p.id);h.action.setText(activity.db.isFavorite(activity.uid,p.id)?"♥ 已收藏":"♡ 收藏");}));}
    }
}
