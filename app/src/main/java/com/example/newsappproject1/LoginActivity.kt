package com.example.newsappproject1

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.newsappproject1.MainSearchActivity
import com.example.newsappproject1.ui.theme.NewsAppProject1Theme


class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NewsAppProject1Theme {
                LoginApp(loginSuccessful = { username ->
                    val prefs = getSharedPreferences(PREFS_FILE, Context.MODE_PRIVATE)
                    prefs.edit().putString(USERNAME_KEY, username).apply()

                    startActivity(Intent(this, MainSearchActivity::class.java))
                    finish()
                })
            }
        }
    }
}

@Composable
fun LoginApp(loginSuccessful: (String) -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("PREFS_FILE", Context.MODE_PRIVATE) }

    var username by remember {
        mutableStateOf(prefs.getString("username", "") ?: "Enter your Username")
    }
    var password by remember { mutableStateOf("") }


    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Gray),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Top,

        ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp)
                .background(Color(0xFF6A1B9A))
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "ANDROID NEWS LOGIN!",
                color = Color.Red,
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(70.dp))

        OutlinedTextField(
            value = username,
            onValueChange = { newText -> username = newText.filter { !it.isWhitespace()} },
            label = { Text("Enter your name") },
            singleLine = true,
            //isError = username.isNotBlank() && !isUsernameValid,
            modifier = Modifier.fillMaxWidth(0.8f)
        )

        Spacer(Modifier.height(70.dp))

        TextField(
            value = password,
            onValueChange = { newText -> password = newText.filter { !it.isWhitespace()} },
            label = { Text("Enter your password") },
            visualTransformation = PasswordVisualTransformation(),
            singleLine = true,
            modifier = Modifier.fillMaxWidth(0.8f)
        )

        Spacer(Modifier.height(70.dp))

        Button(
            onClick = { loginSuccessful(username) },
            enabled = usernameValidLength(username) && passwordValidLength(password),
            modifier = Modifier
                .fillMaxWidth(0.8f)
                .height(50.dp)
        ) {
            Text(
                text = "Login",
                fontSize = 25.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

fun usernameValidLength (username: String): Boolean {
    return username.length >= 5 && !username.contains(" ")
}
fun passwordValidLength (password: String): Boolean {
    return password.length >= 8 && !password.contains(" ")
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    NewsAppProject1Theme {
        //MyMap()
        LoginApp(
            loginSuccessful = {}
        )
    }
}