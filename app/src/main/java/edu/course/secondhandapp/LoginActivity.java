package edu.course.secondhandapp;
import android.os.Bundle;
public class LoginActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);if(uid>0&&db.user(uid)!=null){loginAs(uid);return;}setContentView(R.layout.activity_login);click(R.id.register,()->page(RegisterActivity.class));click(R.id.login,()->runSafe(()->{String email=value(R.id.email),pw=password(R.id.password);if(email.isEmpty()||pw.isEmpty())throw new IllegalArgumentException("請輸入 Email 與密碼");long id=db.login(email,pw);if(id<0)throw new IllegalArgumentException("帳號或密碼錯誤");loginAs(id);}));}
}
