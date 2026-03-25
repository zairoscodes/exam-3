package edu.charlotte.assignment10;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import edu.charlotte.assignment10.fragments.CreateForumFragment;
import edu.charlotte.assignment10.fragments.ForumFragment;
import edu.charlotte.assignment10.fragments.ForumsFragment;
import edu.charlotte.assignment10.fragments.LoginFragment;
import edu.charlotte.assignment10.fragments.SignUpFragment;

public class MainActivity extends AppCompatActivity implements LoginFragment.LoginListener,
        SignUpFragment.SignUpListener,
        ForumsFragment.ForumsListener,
        CreateForumFragment.CreateForumListener {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new LoginFragment())
                .commit();
    }

    @Override
    public void createNewAccount() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new SignUpFragment())
                .commit();
    }

    @Override
    public void loginSuccess() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new ForumsFragment())
                .commit();
    }

    @Override
    public void cancelCreateAccount() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new LoginFragment())
                .commit();
    }

    @Override
    public void logout() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new LoginFragment())
                .commit();
    }

    @Override
    public void createNewForum() {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, new CreateForumFragment())
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void openForum(Forum forum) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.main, ForumFragment.newInstance(forum))
                .addToBackStack(null)
                .commit();
    }

    @Override
    public void cancelCreateForum() {
        getSupportFragmentManager().popBackStack();
    }

    @Override
    public void forumCreated() {
        getSupportFragmentManager().popBackStack();
    }
}