package edu.course.secondhandapp;
import android.os.Bundle;
public class RegisterActivity extends BaseActivity {
    @Override protected void onCreate(Bundle b){super.onCreate(b);setContentView(R.layout.activity_register);back();click(R.id.register,()->runSafe(()->{String pw=password(R.id.password);if(!pw.equals(password(R.id.confirm)))throw new IllegalArgumentException("兩次密碼不一致");db.register(value(R.id.name),value(R.id.email),pw);toast("註冊成功，請登入");finish();}));}
}
