package edu.course.secondhandapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.util.Base64;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** All marketplace writes are restricted by the current user's role and product/order state. */
public final class MarketDb extends SQLiteOpenHelper {
    public static final String[] CATEGORIES={"書籍","電子產品","生活用品","服飾","其他"};
    public static final String[] CONDITIONS={"全新","近全新","良好","普通","有使用痕跡"};
    public static final long LISTING_DURATION_MS = 30L * 24 * 60 * 60 * 1000;
    public MarketDb(Context c){super(c,"campus_market.db",null,2);}
    @Override public void onConfigure(SQLiteDatabase db){db.setForeignKeyConstraintsEnabled(true);}
    @Override public void onCreate(SQLiteDatabase db){
        db.execSQL("CREATE TABLE users(userId INTEGER PRIMARY KEY AUTOINCREMENT,name TEXT NOT NULL,email TEXT NOT NULL COLLATE NOCASE UNIQUE,passwordHash TEXT NOT NULL,salt TEXT NOT NULL)");
        db.execSQL("CREATE TABLE products(productId INTEGER PRIMARY KEY AUTOINCREMENT,sellerId INTEGER NOT NULL REFERENCES users(userId),title TEXT NOT NULL,price INTEGER NOT NULL CHECK(price>=0),category TEXT NOT NULL,condition TEXT NOT NULL,description TEXT NOT NULL,imagePath TEXT NOT NULL DEFAULT '',status TEXT NOT NULL CHECK(status IN ('available','reserved','sold','withdrawn')),createdAt INTEGER NOT NULL,listedAt INTEGER NOT NULL,expiresAt INTEGER NOT NULL,withdrawReason TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE favorites(userId INTEGER NOT NULL REFERENCES users(userId),productId INTEGER NOT NULL REFERENCES products(productId),createdAt INTEGER NOT NULL,PRIMARY KEY(userId,productId))");
        db.execSQL("CREATE TABLE transactions(transactionId INTEGER PRIMARY KEY AUTOINCREMENT,productId INTEGER NOT NULL REFERENCES products(productId),buyerId INTEGER NOT NULL REFERENCES users(userId),sellerId INTEGER NOT NULL REFERENCES users(userId),price INTEGER NOT NULL CHECK(price>=0),status TEXT NOT NULL CHECK(status IN ('pending','paid','shipped','completed','cancelled','disputed')),paymentStatus TEXT NOT NULL CHECK(paymentStatus IN ('unpaid','escrow','released','refunded','frozen')),createdAt INTEGER NOT NULL,updatedAt INTEGER NOT NULL,disputeReason TEXT NOT NULL DEFAULT '',shippedAt INTEGER NOT NULL DEFAULT 0,estimatedDeliveryAt INTEGER NOT NULL DEFAULT 0,CHECK(buyerId<>sellerId))");
        db.execSQL("CREATE UNIQUE INDEX one_active_order ON transactions(productId) WHERE status IN ('pending','paid','shipped','disputed')");
        db.execSQL("CREATE INDEX product_expiry ON products(status,expiresAt)");
        long a=insertUser(db,"王同學","wang@example.com","123456");
        long b=insertUser(db,"林同學","lin@example.com","123456");
        insertProduct(db,a,"二手教科書",200,"書籍","良好","資料結構教科書，少量筆記。","");
        insertProduct(db,a,"藍牙耳機",600,"電子產品","近全新","功能正常，附充電線。","");
        insertProduct(db,b,"運動背包",400,"服飾","良好","適合日常上課使用。","");
        insertProduct(db,b,"保溫杯",150,"生活用品","近全新","500 mL，不鏽鋼保溫杯。","");
        insertProduct(db,a,"筆記型電腦",8000,"電子產品","普通","文書使用，附原廠充電器。","");
    }
    @Override public void onUpgrade(SQLiteDatabase db,int oldVersion,int newVersion){
        if(oldVersion==1 && newVersion==2){
            // Preserve all existing accounts, products, favorites, orders and photos.
            db.execSQL("ALTER TABLE products ADD COLUMN listedAt INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE products ADD COLUMN expiresAt INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE products ADD COLUMN withdrawReason TEXT NOT NULL DEFAULT ''");
            db.execSQL("UPDATE products SET listedAt=createdAt, expiresAt=createdAt+"+LISTING_DURATION_MS);
            db.execSQL("ALTER TABLE transactions ADD COLUMN shippedAt INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE transactions ADD COLUMN estimatedDeliveryAt INTEGER NOT NULL DEFAULT 0");
            db.execSQL("CREATE INDEX product_expiry ON products(status,expiresAt)");
            expireListings(db,System.currentTimeMillis());
        }else{throw new IllegalStateException("不支援的資料庫升級版本");}
    }

    // No external server is required. Only unsold, available listings expire.
    private static int expireListings(SQLiteDatabase db,long now){
        return db.update("products",values("status","withdrawn","withdrawReason","expired"),
            "status='available' AND expiresAt<=?",new String[]{Long.toString(now)});
    }
    public int expireListings(){return expireListings(getWritableDatabase(),System.currentTimeMillis());}
    public static String productStatus(Product p){
        return "withdrawn".equals(p.status)&&"expired".equals(p.withdrawReason)
            ?"已到期（自動下架）":status(p.status);
    }
    private static ContentValues values(Object... kv){ContentValues v=new ContentValues();for(int i=0;i<kv.length;i+=2){String k=(String)kv[i];Object o=kv[i+1];if(o instanceof Long)v.put(k,(Long)o);else if(o instanceof Integer)v.put(k,(Integer)o);else v.put(k,(String)o);}return v;}
    private static String hash(String password,byte[] salt){PBEKeySpec spec=new PBEKeySpec(password.toCharArray(),salt,120000,256);try{return Base64.encodeToString(SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded(),Base64.NO_WRAP);}catch(Exception e){throw new IllegalStateException("密碼處理失敗",e);}finally{spec.clearPassword();}}
    private static long insertUser(SQLiteDatabase db,String name,String email,String password){byte[] salt=new byte[16];new SecureRandom().nextBytes(salt);return db.insertOrThrow("users",null,values("name",name,"email",email.toLowerCase(Locale.ROOT),"passwordHash",hash(password,salt),"salt",Base64.encodeToString(salt,Base64.NO_WRAP)));}
    public long register(String name,String email,String password){if(name.trim().isEmpty()||!android.util.Patterns.EMAIL_ADDRESS.matcher(email).matches()||password.length()<6)throw new IllegalArgumentException("請輸入暱稱、有效 Email 及至少六碼密碼");try{return insertUser(getWritableDatabase(),name,email,password);}catch(android.database.sqlite.SQLiteConstraintException e){throw new IllegalArgumentException("此 Email 已註冊");}}
    public long login(String email,String password){try(Cursor c=getReadableDatabase().rawQuery("SELECT userId,passwordHash,salt FROM users WHERE email=?",new String[]{email})){if(c.moveToFirst()){byte[] salt=Base64.decode(c.getString(2),Base64.NO_WRAP);if(MessageDigest.isEqual(Base64.decode(c.getString(1),Base64.NO_WRAP),Base64.decode(hash(password,salt),Base64.NO_WRAP)))return c.getLong(0);}return -1;}}
    public static class User { public long id;public String name,email; }
    public User user(long id){try(Cursor c=getReadableDatabase().rawQuery("SELECT userId,name,email FROM users WHERE userId=?",new String[]{""+id})){if(!c.moveToFirst())return null;User u=new User();u.id=c.getLong(0);u.name=c.getString(1);u.email=c.getString(2);return u;}}
    public void rename(long id,String name){if(name.trim().isEmpty())throw new IllegalArgumentException("暱稱不可空白");if(getWritableDatabase().update("users",values("name",name),"userId=?",new String[]{""+id})!=1)throw new IllegalStateException("會員不存在");}
    public static class Product {public long id,sellerId,price,listedAt,expiresAt;public String title,category,condition,description,imagePath,status,seller,withdrawReason;}
    private static final String PRODUCT="SELECT p.productId,p.sellerId,p.title,p.price,p.category,p.condition,p.description,p.imagePath,p.status,u.name,p.listedAt,p.expiresAt,p.withdrawReason FROM products p JOIN users u ON u.userId=p.sellerId";
    private static Product readProduct(Cursor c){Product p=new Product();p.id=c.getLong(0);p.sellerId=c.getLong(1);p.title=c.getString(2);p.price=c.getLong(3);p.category=c.getString(4);p.condition=c.getString(5);p.description=c.getString(6);p.imagePath=c.getString(7);p.status=c.getString(8);p.seller=c.getString(9);p.listedAt=c.getLong(10);p.expiresAt=c.getLong(11);p.withdrawReason=c.getString(12);return p;}
    private List<Product> products(String sql,String... args){expireListings();List<Product> list=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery(sql,args)){while(c.moveToNext())list.add(readProduct(c));}return list;}
    public Product product(long id){List<Product> l=products(PRODUCT+" WHERE p.productId=?",""+id);return l.isEmpty()?null:l.get(0);}
    public List<Product> search(String keyword,String category,Long min,Long max,int sort){StringBuilder s=new StringBuilder(PRODUCT+" WHERE p.status='available'");List<String> a=new ArrayList<>();if(!keyword.isEmpty()){s.append(" AND instr(lower(p.title),lower(?))>0");a.add(keyword);}if(!category.isEmpty()){s.append(" AND p.category=?");a.add(category);}if(min!=null){s.append(" AND p.price>=?");a.add(""+min);}if(max!=null){s.append(" AND p.price<=?");a.add(""+max);}s.append(sort==1?" ORDER BY p.price ASC,p.productId DESC":sort==2?" ORDER BY p.price DESC,p.productId DESC":" ORDER BY p.listedAt DESC,p.productId DESC");return products(s.toString(),a.toArray(new String[0]));}
    public List<Product> mine(long id){return products(PRODUCT+" WHERE p.sellerId=? ORDER BY p.productId DESC",""+id);}
    public List<Product> favorites(long id){return products(PRODUCT+" JOIN favorites f ON f.productId=p.productId WHERE f.userId=? ORDER BY f.createdAt DESC",""+id);}
    public boolean isFavorite(long user,long product){try(Cursor c=getReadableDatabase().rawQuery("SELECT 1 FROM favorites WHERE userId=? AND productId=?",new String[]{""+user,""+product})){return c.moveToFirst();}}
    public void toggleFavorite(long user,long product){SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{int n=db.delete("favorites","userId=? AND productId=?",new String[]{""+user,""+product});if(n==0)db.insertOrThrow("favorites",null,values("userId",user,"productId",product,"createdAt",System.currentTimeMillis()));db.setTransactionSuccessful();}finally{db.endTransaction();}}
    public void removeFavorite(long user,long product){getWritableDatabase().delete("favorites","userId=? AND productId=?",new String[]{""+user,""+product});}
    private static long insertProduct(SQLiteDatabase db,long seller,String title,long price,String category,String condition,String description,String path){long now=System.currentTimeMillis();return db.insertOrThrow("products",null,values("sellerId",seller,"title",title,"price",price,"category",category,"condition",condition,"description",description,"imagePath",path,"status","available","createdAt",now,"listedAt",now,"expiresAt",now+LISTING_DURATION_MS,"withdrawReason",""));}
    public long saveProduct(long seller,long id,String title,long price,String category,String condition,String description,String path){if(title.trim().isEmpty()||description.trim().isEmpty()||price<0||category.isEmpty()||condition.isEmpty()||(id<0&&path.isEmpty()))throw new IllegalArgumentException("請填妥商品資料並選擇照片");expireListings();SQLiteDatabase db=getWritableDatabase();if(id<0)return insertProduct(db,seller,title,price,category,condition,description,path);if(db.update("products",values("title",title,"price",price,"category",category,"condition",condition,"description",description,"imagePath",path),"productId=? AND sellerId=? AND status IN ('available','withdrawn')",new String[]{""+id,""+seller})!=1)throw new IllegalStateException("僅能修改自己的上架或下架商品");return id;}
    public void listing(long seller,long product,boolean publish){
        expireListings();
        long now=System.currentTimeMillis();
        ContentValues changes=publish
            ?values("status","available","listedAt",now,"expiresAt",now+LISTING_DURATION_MS,"withdrawReason","")
            :values("status","withdrawn","withdrawReason","manual");
        if(getWritableDatabase().update("products",changes,"productId=? AND sellerId=? AND status=?",
            new String[]{""+product,""+seller,publish?"withdrawn":"available"})!=1)
            throw new IllegalStateException("目前無法變更上架狀態");
    }
    public void buy(long buyer,long id){
        // Expire before entering the order transaction, so a rejected order cannot roll back expiration.
        expireListings();SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{
        Product p=null;try(Cursor c=db.rawQuery(PRODUCT+" WHERE p.productId=?",new String[]{""+id})){if(c.moveToFirst())p=readProduct(c);}if(user(buyer)==null)throw new IllegalStateException("請先登入");if(p==null||!p.status.equals("available"))throw new IllegalStateException("商品目前不可購買");if(p.sellerId==buyer)throw new IllegalStateException("不能購買自己的商品");long now=System.currentTimeMillis();if(db.update("products",values("status","reserved"),"productId=? AND status='available' AND expiresAt>?",new String[]{""+id,""+now})!=1)throw new IllegalStateException("商品已到期或已被保留");db.insertOrThrow("transactions",null,values("productId",id,"buyerId",buyer,"sellerId",p.sellerId,"price",p.price,"status","pending","paymentStatus","unpaid","createdAt",now,"updatedAt",now));db.setTransactionSuccessful();}finally{db.endTransaction();}}
    public static class Order {public long id,productId,buyerId,sellerId,price,createdAt,shippedAt,estimatedDeliveryAt;public String title,status,paymentStatus,other,reason;}
    private static final String ORDERS="SELECT t.transactionId,t.productId,t.buyerId,t.sellerId,t.price,t.status,t.paymentStatus,t.createdAt,p.title,b.name,s.name,t.disputeReason,t.shippedAt,t.estimatedDeliveryAt FROM transactions t JOIN products p ON p.productId=t.productId JOIN users b ON b.userId=t.buyerId JOIN users s ON s.userId=t.sellerId";
    private static Order readOrder(Cursor c,boolean selling){Order o=new Order();o.id=c.getLong(0);o.productId=c.getLong(1);o.buyerId=c.getLong(2);o.sellerId=c.getLong(3);o.price=c.getLong(4);o.status=c.getString(5);o.paymentStatus=c.getString(6);o.createdAt=c.getLong(7);o.title=c.getString(8);o.other=c.getString(selling?9:10);o.reason=c.getString(11);o.shippedAt=c.getLong(12);o.estimatedDeliveryAt=c.getLong(13);return o;}
    public List<Order> orders(long user,boolean selling){List<Order> list=new ArrayList<>();try(Cursor c=getReadableDatabase().rawQuery(ORDERS+(selling?" WHERE t.sellerId=?":" WHERE t.buyerId=?")+" ORDER BY t.transactionId DESC",new String[]{""+user})){while(c.moveToNext())list.add(readOrder(c,selling));}return list;}
    /** Simulated money states only: no external payment service. Cancellation allowed before shipping. */
    public void transition(long actor,long id,String action,String reason){transition(actor,id,action,reason,0);}
    public void transition(long actor,long id,String action,String reason,long estimatedDeliveryAt){SQLiteDatabase db=getWritableDatabase();db.beginTransaction();try{Order o;try(Cursor c=db.rawQuery(ORDERS+" WHERE t.transactionId=?",new String[]{""+id})){if(!c.moveToFirst())throw new IllegalStateException("交易不存在");o=readOrder(c,false);}boolean buyer=actor==o.buyerId,seller=actor==o.sellerId;String next=null,payment=o.paymentStatus,productState=null;long now=System.currentTimeMillis();
        if(buyer&&action.equals("pay")&&o.status.equals("pending")){next="paid";payment="escrow";}
        else if(seller&&action.equals("ship")&&o.status.equals("paid")){
            if(estimatedDeliveryAt<=now)throw new IllegalArgumentException("預計送達時間必須晚於確認出貨時間");
            next="shipped";
        }
        else if(buyer&&action.equals("receive")&&o.status.equals("shipped")){next="completed";payment="released";productState="sold";}
        else if(buyer&&action.equals("cancel")&&(o.status.equals("pending")||o.status.equals("paid"))){next="cancelled";payment=o.status.equals("paid")?"refunded":"unpaid";try(Cursor c=db.rawQuery("SELECT expiresAt FROM products WHERE productId=?",new String[]{""+o.productId})){
            if(!c.moveToFirst())throw new IllegalStateException("商品不存在");
            productState=c.getLong(0)<=now?"withdrawn":"available";
        }}
        else if(buyer&&action.equals("dispute")&&o.status.equals("shipped")){if(reason.trim().isEmpty())throw new IllegalArgumentException("請輸入爭議原因");next="disputed";payment="frozen";}
        if(next==null)throw new IllegalStateException("目前狀態或身分不允許此操作");
        ContentValues v=values("status",next,"paymentStatus",payment,"updatedAt",now);if(next.equals("shipped")){v.put("shippedAt",now);v.put("estimatedDeliveryAt",estimatedDeliveryAt);}if(next.equals("disputed"))v.put("disputeReason",reason);
        if(db.update("transactions",v,"transactionId=? AND status=?",new String[]{""+id,o.status})!=1)throw new IllegalStateException("交易狀態已變更");
        if(productState!=null&&db.update("products",values("status",productState,"withdrawReason","withdrawn".equals(productState)?"expired":""),"productId=? AND status='reserved'",new String[]{""+o.productId})!=1)throw new IllegalStateException("商品狀態不一致");
        db.setTransactionSuccessful();}finally{db.endTransaction();}}
    public static String status(String s){switch(s){case "available":return "上架中";case "reserved":return "保留中";case "sold":return "已售出";case "withdrawn":return "已下架";case "pending":return "待付款";case "paid":return "待出貨";case "shipped":return "待收貨";case "completed":return "已完成";case "cancelled":return "已取消";case "disputed":return "爭議處理中";case "unpaid":return "未付款";case "escrow":return "託管中";case "released":return "已模擬撥款";case "refunded":return "已模擬退款";case "frozen":return "款項凍結";default:return s;}}
}
