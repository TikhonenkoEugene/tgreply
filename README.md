# 📦 Telegram Auto-Forwarder (TDLib + TDLight)
This application is a lightweight Telegram message processor built using TDLib through the TDLight Java bindings.
It automatically receives incoming messages and forwards them to a specified target chat, converting them into a custom text format.
The app is designed to run on Linux servers as a long-running service (systemd), using TDLib local storage for authentication.
### 🚀 Features
* Automatically receives incoming messages
* Sends formatted text to a target chat, for example: From: John Doe Text: Hello!
* If a user sends a sticker, it sends a text message: From: John Doe Sent a sticker!
* Marks messages as read
* Uses TDLib persistent session (tdlib-db/)
* Works on Linux (x86_64) using packaged native TDLib libraries
### 📁 Project Structure
* tgreply/
* ├── src/main/java/org/qadev/Main.java
* ├── pom.xml
* ├── target/tgreply.jar
* └── tdlib-db/       ← created automatically
### 🔧 Requirements
- Java 21+
- Debian/Ubuntu x86_64
- TDLight Java native libs (bundled automatically in the jar)
- Ability to receive Telegram login code (SMS or Telegram message)
### 📦 Deployment on Linux (Debian)
1. Copy the jar
   scp target/tgreply.jar admin@your-server:/home/admin/
2. Create TDLib database directory
   mkdir -p /home/admin/tdlib-db
   chmod 755 /home/admin/tdlib-db
3. Run manually for the first authentication
   java -jar /home/admin/tgreply.jar
### 🔐 First Launch & Authentication (Mandatory)
_During the first run, you will see: AuthorizationStateWaitCode: Enter the authentication code:_
#### Steps:
- Telegram sends you a login code (SMS or message on another device)
- Enter that code directly in the terminal
- After success, the session is stored under tdlib-db/
- Future runs won’t require the code unless the session is deleted
### 🔄 Run as systemd Service (Autostart)
1. Create a service file
   sudo nano /etc/systemd/system/tgreply.service
##### Insert:
`[Unit] 
Description=Telegram Auto-Forwarder
After=network.target
[Service]
User=admin
WorkingDirectory=/home/admin
ExecStart=/usr/bin/java -jar /home/admin/tgreply.jar
Restart=always
[Install]
WantedBy=multi-user.target`
2. Reload systemd
   sudo systemctl daemon-reload
3. Enable autostart
   sudo systemctl enable tgreply
4. Start the service
   sudo systemctl start tgreply
5. Check logs
   journalctl -u tgreply -f
### 📝 Logging
_TDLight logs are displayed in the console or inside systemd logs._
##### 🛠 Build from source mvn clean package
- Jar will appear as: target/tgreply.jar
### 🤝 Contribution
Pull requests and improvements are welcome.
### 📜 License
This project uses TDLib and TDLight (Apache 2.0).