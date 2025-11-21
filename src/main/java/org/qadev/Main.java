package org.qadev;

import it.tdlight.*;
import it.tdlight.jni.TdApi;
import it.tdlight.util.UnsupportedNativeLibraryException;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.Scanner;

public class Main {
    private static TelegramClient client;
    private static Scanner scanner;
    private static Properties config;

    public static void main(String[] args) throws UnsupportedNativeLibraryException {
        Init.init();
        Log.setLogMessageHandler(1, new Slf4JLogMessageHandler());

        ClientFactory clientManager = ClientFactory.create();
        client = clientManager.createClient();
        client.initialize(Main::onUpdate, Main::onUpdateError, Main::onError);
        scanner = new Scanner(System.in);
        config = loadConfig();

        TdApi.SetTdlibParameters parameters = new TdApi.SetTdlibParameters();
        parameters.databaseDirectory = Paths.get("tdlib-db").toAbsolutePath().toString();
        parameters.useFileDatabase = true;
        parameters.useMessageDatabase = true;
        parameters.useSecretChats = true;
        parameters.apiId = Integer.parseInt(config.getProperty("api_id"));
        parameters.apiHash = config.getProperty("api_hash");
        parameters.systemLanguageCode = "en";
        parameters.deviceModel = "MacOS Client";
        parameters.applicationVersion = "1.0";

        client.send(parameters, result -> {
            if (result.getConstructor() == TdApi.Ok.CONSTRUCTOR) {
                System.out.println("TDLib parameters are set. Waiting for authorization…");
            } else {
                System.err.println("Error setting parameters: " + result);
            }
        });
    }

    private static void onUpdate(TdApi.Object object) {

        if (object instanceof TdApi.UpdateAuthorizationState update) {
            switch (update.authorizationState.getConstructor()) {

                case TdApi.AuthorizationStateWaitPhoneNumber.CONSTRUCTOR -> {
                    client.send(new TdApi.SetAuthenticationPhoneNumber(
                            config.getProperty("phone_number"), null), ignore -> {});
                }

                case TdApi.AuthorizationStateWaitCode.CONSTRUCTOR -> {
                    System.out.println("Enter code from Telegram:");
                    client.send(new TdApi.CheckAuthenticationCode(scanner.nextLine()), ignore -> {});
                }

                case TdApi.AuthorizationStateReady.CONSTRUCTOR -> {
                    System.out.println("Authorization completed!");
                }
            }
        }

        else if (object instanceof TdApi.UpdateNewMessage update) {
            TdApi.Message msg = update.message;
            long fromChatId = msg.chatId;
            long targetUserId = Long.parseLong(config.getProperty("target_id"));

            if (fromChatId == targetUserId) return;

            if (!(msg.senderId instanceof TdApi.MessageSenderUser sender)) return;
            long senderUserId = sender.userId;

            client.send(new TdApi.GetUser(senderUserId), userResult -> {
                if (!(userResult instanceof TdApi.User user)) return;
                String senderName = extractUsername(user);
                String textToSend;

                if (msg.content instanceof TdApi.MessageText textMessage) {
                    String original = textMessage.text.text;
                    textToSend = "From: " + senderName + "\n\n" + original;
                }
                else if (msg.content instanceof TdApi.MessageSticker) {
                    textToSend = "From: " + senderName + "\n\nSent sticker!";
                }
                else {
                    return;
                }

                client.send(new TdApi.CreatePrivateChat(targetUserId, false), chatResult -> {
                    if (!(chatResult instanceof TdApi.Chat chat)) {
                        System.out.println("Chat error: " + chatResult);
                        return;
                    }

                    long targetChatId = chat.id;

                    sendNewMessage(targetChatId, textToSend);
                });
            });
        }
    }

    private static void onUpdateError(Throwable exception) {
        System.out.println("Received an error from updates:");
        exception.printStackTrace();
    }

    private static void onError(Throwable exception) {
        System.out.println("Received an error:");
        exception.printStackTrace();
    }

    private static String extractUsername(TdApi.User user) {
        if (user.usernames != null) {
            if (user.usernames.activeUsernames != null &&
                    user.usernames.activeUsernames.length > 0) {
                return "@" + user.usernames.activeUsernames[0];
            }
            if (user.usernames.editableUsername != null &&
                    !user.usernames.editableUsername.isEmpty()) {
                return "@" + user.usernames.editableUsername;
            }
        }
        return user.firstName +
                (user.lastName == null ? "" : " " + user.lastName);
    }

    private static void sendNewMessage(long chatId, String text) {
        TdApi.InputMessageContent content = new TdApi.InputMessageText(
                new TdApi.FormattedText(text, null),
                null,
                false
        );

        client.send(new TdApi.SendMessage(
                chatId, 0, null, null, null, content), result -> {
            if (result instanceof TdApi.Message) {
                System.out.println("Message sent!");
            } else {
                System.out.println("Send error: " + result);
            }
        });
    }

    private static Properties loadConfig() {
        Properties properties = new Properties();
        try (InputStream input = Main.class.getClassLoader().getResourceAsStream("config.properties")) {
            if (input == null) {
                throw new RuntimeException("config.properties not found in resources!");
            }
            properties.load(input);
        } catch (IOException e) {
            throw new RuntimeException("Failed to load config", e);
        }
        return properties;
    }

}