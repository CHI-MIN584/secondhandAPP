package edu.course.secondhandapp;
import android.os.Bundle;
import android.widget.*;
public class SearchActivity extends BaseActivity {
    private Spinner category,sort;private String key="",cat="";private Long lo,hi;private int order;
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_search);back();category=spinner(R.id.category,allCategories());sort=spinner(R.id.sort,new String[]{"最新上架","價格由低到高","價格由高到低"});String k=getIntent().getStringExtra("keyword");if(k!=null)text(R.id.keyword,k);click(R.id.search,()->runSafe(this::search));click(R.id.clear,()->{text(R.id.keyword,"");text(R.id.min,"");text(R.id.max,"");category.setSelection(0);sort.setSelection(0);search();});search();}
    private Long number(String v){if(v.isEmpty())return null;try{long n=Long.parseLong(v);if(n<0)throw new NumberFormatException();return n;}catch(NumberFormatException e){throw new IllegalArgumentException("價格必須是非負整數");}}
    private void search(){Long a=number(value(R.id.min)),b=number(value(R.id.max));if(a!=null&&b!=null&&a>b)throw new IllegalArgumentException("最低價格不可大於最高價格");key=value(R.id.keyword);cat=category.getSelectedItemPosition()==0?"":category.getSelectedItem().toString();lo=a;hi=b;order=sort.getSelectedItemPosition();refresh();}
    private void refresh(){if(category!=null)showProducts(db.search(key,cat,lo,hi,order),"找不到符合條件的商品，請清除或修改條件。",0,this::refresh);}
    @Override protected void onListingsExpired(){refresh();}
    @Override protected void onResume(){super.onResume();refresh();}
}
