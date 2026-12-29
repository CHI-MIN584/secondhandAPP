package edu.course.secondhandapp;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
public class CategoryActivity extends BaseActivity {
    private Spinner category;
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_category);back();category=spinner(R.id.category,allCategories());category.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener(){public void onItemSelected(AdapterView<?> a,View v,int p,long id){refresh();}public void onNothingSelected(AdapterView<?> a){}});}
    private void refresh(){if(category==null)return;String c=category.getSelectedItemPosition()==0?"":category.getSelectedItem().toString();showProducts(db.search("",c,null,null,0),"此分類暫無商品",0,this::refresh);}
    @Override protected void onListingsExpired(){refresh();}
    @Override protected void onResume(){super.onResume();refresh();}
}
