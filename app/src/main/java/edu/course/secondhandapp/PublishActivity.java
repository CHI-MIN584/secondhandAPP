package edu.course.secondhandapp;

import android.net.Uri;
import android.os.Bundle;
import android.graphics.BitmapFactory;
import android.widget.*;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts;
import java.io.*;
import java.util.UUID;

public class PublishActivity extends BaseActivity {
    private long productId=-1;private String originalPath="",selectedPath="";private boolean saved=false;
    private Spinner category,condition;
    private final ActivityResultLauncher<PickVisualMediaRequest> picker=registerForActivityResult(new ActivityResultContracts.PickVisualMedia(),this::onPhoto);
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(!requireUser())return;setContentView(R.layout.activity_publish);back();category=spinner(R.id.category,MarketDb.CATEGORIES);condition=spinner(R.id.condition,MarketDb.CONDITIONS);productId=getIntent().getLongExtra("productId",-1);
        if(productId>0){MarketDb.Product p=db.product(productId);if(p==null||p.sellerId!=uid||(!p.status.equals("available")&&!p.status.equals("withdrawn"))){toast("無法修改此商品");finish();return;}originalPath=p.imagePath;selectedPath=originalPath;text(R.id.title,p.title);text(R.id.price,""+p.price);text(R.id.description,p.description);category.setSelection(indexOf(MarketDb.CATEGORIES,p.category));condition.setSelection(indexOf(MarketDb.CONDITIONS,p.condition));text(R.id.save,"儲存商品修改");}
        if(b!=null)selectedPath=b.getString("selectedPath",originalPath);photo(findViewById(R.id.photo),selectedPath);
        click(R.id.pick,()->picker.launch(new PickVisualMediaRequest.Builder().setMediaType(ActivityResultContracts.PickVisualMedia.ImageOnly.INSTANCE).build()));
        click(R.id.save,()->runSafe(this::save));
    }
    private int indexOf(String[] a,String v){for(int i=0;i<a.length;i++)if(a[i].equals(v))return i;return 0;}
    private void onPhoto(Uri uri){if(uri==null)return;File dir=new File(getFilesDir(),"product_photos");if(!dir.isDirectory()&&!dir.mkdirs()){error("無法建立圖片目錄");return;}File dest=new File(dir,UUID.randomUUID()+".img");try(InputStream in=getContentResolver().openInputStream(uri);OutputStream out=new FileOutputStream(dest)){if(in==null)throw new IOException("無法開啟圖片");byte[] buf=new byte[8192];long total=0;int n;while((n=in.read(buf))!=-1){total+=n;if(total>25L*1024*1024)throw new IOException("圖片請小於 25 MB");out.write(buf,0,n);}}catch(IOException|RuntimeException e){dest.delete();error(e.getMessage());return;}
        BitmapFactory.Options bounds=new BitmapFactory.Options();bounds.inJustDecodeBounds=true;BitmapFactory.decodeFile(dest.getAbsolutePath(),bounds);if(bounds.outWidth<=0||bounds.outHeight<=0){dest.delete();error("圖片格式無法讀取，請選 JPEG 或 PNG");return;}
        discardDraft();selectedPath=dest.getAbsolutePath();photo(findViewById(R.id.photo),selectedPath);
    }
    private void save(){String title=value(R.id.title),desc=value(R.id.description);long price;try{price=Long.parseLong(value(R.id.price));if(price<0)throw new NumberFormatException();}catch(NumberFormatException e){throw new IllegalArgumentException("價格必須為非負整數");}
        if(productId<0&&selectedPath.isEmpty())throw new IllegalArgumentException("請選擇商品照片");db.saveProduct(uid,productId,title,price,category.getSelectedItem().toString(),condition.getSelectedItem().toString(),desc,selectedPath);saved=true;if(!originalPath.equals(selectedPath)&&!originalPath.isEmpty())deletePrivatePhoto(originalPath);toast("商品已儲存");finish();}
    private void deletePrivatePhoto(String path){File f=new File(path);if(f.getParentFile()!=null&&f.getParentFile().equals(new File(getFilesDir(),"product_photos")))f.delete();}
    private void discardDraft(){if(!selectedPath.isEmpty()&&!selectedPath.equals(originalPath))deletePrivatePhoto(selectedPath);}
    @Override protected void onSaveInstanceState(Bundle b){b.putString("selectedPath",selectedPath);super.onSaveInstanceState(b);}
    @Override protected void onDestroy(){if(isFinishing()&&!saved)discardDraft();super.onDestroy();}
}
