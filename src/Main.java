import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.scene.layout.HBox;
import javafx.scene.control.ScrollPane;

import javafx.stage.Stage;
import java.util.*;
import javafx.geometry.Pos;
import javafx.geometry.Insets;
import javafx.scene.input.KeyCombination;
import javafx.animation.*;
import java.time.LocalDateTime;
import javafx.util.Duration;
import java.io.*;
import javafx.scene.chart.PieChart;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.CategoryAxis;
import javafx.scene.chart.NumberAxis;
import javafx.scene.chart.XYChart;
import com.github.sarxos.webcam.Webcam;
import javax.sound.sampled.*;
import javafx.scene.layout.StackPane;


import javafx.scene.input.KeyEvent;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.File;
import org.bytedeco.javacv.*;
import org.bytedeco.ffmpeg.global.avcodec;
import java.time.LocalDateTime;





public class Main extends Application {
    private boolean examGiven = false;
    private List<String> cheatingLogs = new ArrayList<>();
    private Timeline timeline;
    private int[] score = {0};
    private int totalTime = 600;
    private boolean darkMode = false;
// example: 10 minutes (600 seconds)

    //  private Map<String, Integer> leaderboard = new HashMap<>();
    private String currentUser = "";
    private List<Player> leaderboard = new ArrayList<>();
    private Map<String, Map<String, Double>> examResults = new HashMap<>();
    private String selectedExamType = "";
    private Map<String, Integer> previousRanks = new HashMap<>();
    private String generatedCaptcha = "";
    private Webcam webcam;
   // private boolean recording = false;
   private boolean isRecording = false;
    //private File videoFolder;
    private volatile boolean recording = false;
    private Thread recordingThread;
    private FFmpegFrameRecorder recorder;
    private Java2DFrameConverter converter = new Java2DFrameConverter();
    private boolean micWorking = true;
    //private Webcam webcam;
    //private FFmpegFrameRecorder recorder;

    // ================= GLOBAL UI STYLES =================

    //    private String backgroundStyle() {
//        return "-fx-background-color: linear-gradient(to bottom right, #ffb347, #ffffff);";
//    }
    private String backgroundStyle() {

        if (darkMode) {
            return "-fx-background-color: linear-gradient(to bottom right, #1e1e1e, #2c3e50);";
        } else {
            return "-fx-background-color: linear-gradient(to bottom right, #ffb347, #ffffff);";
        }
    }

    private Button createExitButton(Stage stage) {

        Button exitBtn = new Button("❌ Exit");
        exitBtn.setPrefWidth(150);

        exitBtn.setStyle(
                "-fx-background-color: #d32f2f;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 20;"
        );

        exitBtn.setOnAction(e -> {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
            confirm.setTitle("Exit Application");
            confirm.setHeaderText(null);
            confirm.setContentText("Are you sure you want to exit?");

            Optional<ButtonType> result = confirm.showAndWait();
            if (result.isPresent() && result.get() == ButtonType.OK) {
                showReviewPage(stage);

            }
        });

        return exitBtn;
    }

    private void maximize(Stage stage) {
        stage.setMaximized(true);
    }

    private String buttonStyle() {
        return "-fx-background-color: #ff8c00;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 20;" +
                "-fx-padding: 8 20 8 20;";
    }

    private String buttonHoverStyle() {
        return "-fx-background-color: #ff6600;" +
                "-fx-text-fill: white;" +
                "-fx-font-size: 14px;" +
                "-fx-font-weight: bold;" +
                "-fx-background-radius: 20;" +
                "-fx-padding: 8 20 8 20;";
    }

    private String titleStyle() {
        return "-fx-font-size: 26px;" +
                "-fx-font-weight: bold;" +
                "-fx-text-fill: #ff6600;";
    }

    private void applyHoverEffect(Button btn) {
        btn.setStyle(buttonStyle());

        btn.setOnMouseEntered(e -> btn.setStyle(buttonHoverStyle()));
        btn.setOnMouseExited(e -> btn.setStyle(buttonStyle()));
    }

    private void applyFade(Scene scene) {
        scene.getRoot().setOpacity(0);
        FadeTransition fade = new FadeTransition(Duration.seconds(1), scene.getRoot());
        fade.setFromValue(0);
        fade.setToValue(1);
        fade.play();
    }
    private void enableFullScreen(Stage stage) {
        stage.setFullScreen(true);
        stage.setFullScreenExitHint("");
        stage.setFullScreenExitKeyCombination(KeyCombination.NO_MATCH);
    }

    // ===== ORANGE + WHITE BACKGROUND =====
    private String orangeWhiteBackground() {
        return "-fx-background-color: linear-gradient(to bottom right, #ff9933, #ffffff);";
    }

    private void handleExit(Stage stage) {
        showReviewPage(stage);
    }

    // ===== BUTTON HOVER EFFECT =====
    private void applyButtonEffects(Button button) {

        button.setStyle(
                "-fx-background-color: #ff6600;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 25;" +
                        "-fx-padding: 8 20 8 20;"
        );

        button.setOnMouseEntered(e ->
                button.setStyle(
                        "-fx-background-color: #ff8533;" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-background-radius: 25;" +
                                "-fx-padding: 8 20 8 20;"
                )
        );


        button.setOnMouseExited(e ->
                button.setStyle(
                        "-fx-background-color: #ff6600;" +
                                "-fx-text-fill: white;" +
                                "-fx-font-weight: bold;" +
                                "-fx-background-radius: 25;" +
                                "-fx-padding: 8 20 8 20;"
                )
        );
    }

    // ===== FADE ANIMATION =====


    @Override
    public void start(Stage stage) {
        Button startButton = new Button("Start Recording");
        Button stopButton = new Button("Stop Recording");

        startButton.setOnAction(e -> {
            try {
                startRecording();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
        });
        stopButton.setOnAction(e -> {

            stopRecording();

            showResult(stage, score[0], 10); // 10 = total questions

        });

        loadLeaderboardFromFile();
        stage.setTitle("Online Examination System");

        stage.setOnCloseRequest(event -> {

            stopRecording();   // ✅ ADD THIS LINE

            event.consume();   // keep this if you want review page
            showReviewPage(stage);
        });
        showLoginPage(stage);

    }
    private void showLoginPage(Stage stage) {

        // ===== TITLE =====
        Label title = new Label("📝 Online Examination System");
        title.setStyle("-fx-font-size: 32px; -fx-font-weight: bold; -fx-text-fill: #ff6f00;");

        Label subtitle = new Label("Login to Continue");
        subtitle.setStyle("-fx-font-size: 16px; -fx-text-fill: #555;");

        // ===== USERNAME FIELD =====
        TextField username = new TextField();
        username.setPromptText("Username");
        username.setMaxWidth(250);
        username.setPrefHeight(35);
        username.setStyle(
                "-fx-background-radius: 20;" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-color: #ff8c00;" +
                        "-fx-padding: 5 15 5 15;"
        );

        // ===== PASSWORD FIELD =====
        PasswordField password = new PasswordField();
        password.setPromptText("Password");
        password.setMaxWidth(250);
        password.setPrefHeight(35);
        password.setStyle(
                "-fx-background-radius: 20;" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-color: #ff8c00;" +
                        "-fx-padding: 5 15 5 15;"
        );
        generatedCaptcha = generateCaptcha();

        Label captchaLabel = new Label("Captcha: " + generatedCaptcha);
        captchaLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #333;");

        TextField captchaInput = new TextField();
        captchaInput.setPromptText("Enter Captcha");
        captchaInput.setMaxWidth(250);
        captchaInput.setPrefHeight(35);
        captchaInput.setStyle(
                "-fx-background-radius: 20;" +
                        "-fx-border-radius: 20;" +
                        "-fx-border-color: #ff8c00;" +
                        "-fx-padding: 5 15 5 15;"
        );

        Button refreshCaptcha = new Button("🔄 Refresh");
        refreshCaptcha.setOnAction(e -> {
            generatedCaptcha = generateCaptcha();
            captchaLabel.setText("Captcha: " + generatedCaptcha);
        });

        // ===== BUTTONS =====
        Button login = new Button("Login");
        Button register = new Button("Register");

        login.setPrefWidth(120);
        register.setPrefWidth(120);

        applyHoverEffect(login);
        applyHoverEffect(register);

        // ===== MESSAGE LABEL =====
        Label message = new Label();
        message.setStyle("-fx-text-fill: red;");

        // ===== LOGIN ACTION =====
        login.setOnAction(e -> {

            String user = username.getText().trim();
            String pass = password.getText().trim();
            String enteredCaptcha = captchaInput.getText().trim();

            if (user.isEmpty() || pass.isEmpty() || enteredCaptcha.isEmpty()) {
                message.setText("Please fill all fields.");
                return;
            }

            if (!enteredCaptcha.equals(generatedCaptcha)) {
                message.setText("Invalid Captcha! Try again.");
                generatedCaptcha = generateCaptcha();
                captchaLabel.setText("Captcha: " + generatedCaptcha);
                captchaInput.clear();
                return;
            }

            // If everything correct
            message.setText("Login Successful ✅");
            currentUser = user;
            showInformationPage(stage);
        });

        register.setOnAction(e -> message.setText("Register button clicked"));

        // ===== BUTTON ROW =====
        HBox buttonBox = new HBox(20, login, register);
        buttonBox.setAlignment(Pos.CENTER);

        // ===== CARD DESIGN =====
        VBox card = new VBox(15,
                title,
                subtitle,
                username,
                password,
                captchaLabel,
                captchaInput,
                refreshCaptcha,
                buttonBox,
                message
        );

        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(40));
        card.setMaxWidth(400);

        card.setStyle(
                "-fx-background-color: white;" +
                        "-fx-background-radius: 20;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 20,0,0,5);"
        );

        // ===== ROOT BACKGROUND =====
        StackPane root = new StackPane(card);
        root.setStyle("-fx-background-color: linear-gradient(to right, #ffb347, #ffcc33);");

        Scene scene = new Scene(root, 900, 600);

        applyFade(scene);

        stage.setScene(scene);
       // enableFullScreen(true);
        stage.show();
    }
    private void showDashboard(Stage stage) {

        Label label = new Label("Select Exam Type");
        label.setStyle(titleStyle());

        Button eng = new Button("Engineering");
        Button upsc = new Button("UPSC");
        Button ssc = new Button("SSC");
        Button boards = new Button("Boards");

        applyHoverEffect(eng);
        applyHoverEffect(upsc);
        applyHoverEffect(ssc);
        applyHoverEffect(boards);
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        eng.setOnAction(e -> showSubjects(stage, "Engineering"));
        upsc.setOnAction(e -> showSubjects(stage, "UPSC"));
        ssc.setOnAction(e -> showSubjects(stage, "SSC"));
        boards.setOnAction(e -> showSubjects(stage, "Boards"));

        Button exitBtn = createExitButton(stage);

        VBox layout = new VBox(15, label, eng, upsc, ssc, boards, themeToggle, exitBtn);

        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(40));
        layout.setStyle(backgroundStyle());


        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();


    }


    private void askCameraPermission(Stage stage) {

        Stage popup = new Stage();
        popup.setTitle("Camera Verification");

        Label icon = new Label("🎥");
        icon.setStyle("-fx-font-size: 50px;");

        Label title = new Label("Camera Access Required");
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold; -fx-text-fill: #2E86C1;");

        Label message = new Label(
                "This exam requires live camera monitoring.\n" +
                        "Please allow camera access to continue."
        );
        message.setStyle("-fx-font-size: 14px; -fx-text-fill: #444;");
        message.setWrapText(true);

        Button allowBtn = new Button("✔ Allow Camera");
        allowBtn.setStyle(
                "-fx-background-color: #27AE60;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8;"
        );

        Button exitBtn = new Button("✖ Exit");
        exitBtn.setStyle(
                "-fx-background-color: #E74C3C;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8;"
        );

        allowBtn.setPrefWidth(150);
        exitBtn.setPrefWidth(150);

        HBox buttonBox = new HBox(20, allowBtn, exitBtn);
        buttonBox.setAlignment(Pos.CENTER);

        VBox layout = new VBox(20, icon, title, message, buttonBox);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle(
                "-fx-padding: 30;" +
                        "-fx-background-color: linear-gradient(to bottom right, #EBF5FB, #D6EAF8);" +
                        "-fx-background-radius: 15;"
        );

        Scene scene = new Scene(layout, 420, 300);
        popup.setScene(scene);
        popup.show();
        allowBtn.setOnAction(e -> {

            if (!micWorking) {
                showMicPermissionGuide();
                return;
            }

            startRecording();   // ✅ YAHI STEP 5 HAI

            popup.close();
            showSuccessPopup(stage, "Camera & Microphone Verified ✅");

        });

        exitBtn.setOnAction(e -> {
            popup.close();
            stage.close();
        });
    }

    private void showSuccessPopup(Stage stage, String text) {

        Stage popup = new Stage();

        Label icon = new Label("✅");
        icon.setStyle("-fx-font-size: 45px;");

        Label msg = new Label(text);
        msg.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #27AE60;");

        Button continueBtn = new Button("Continue");
        continueBtn.setStyle(
                "-fx-background-color: #27AE60;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8;"
        );

        VBox layout = new VBox(20, icon, msg, continueBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle(
                "-fx-padding: 25;" +
                        "-fx-background-color: #E9F7EF;" +
                        "-fx-background-radius: 15;"
        );

        Scene scene = new Scene(layout, 350, 220);
        popup.setScene(scene);
        popup.show();

        continueBtn.setOnAction(e -> {
            popup.close();
            showDashboard(stage);
        });
    }

    private void showErrorPopup(String text) {

        Stage popup = new Stage();

        Label icon = new Label("❌");
        icon.setStyle("-fx-font-size: 45px;");

        Label msg = new Label(text);
        msg.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: #E74C3C;");

        Button closeBtn = new Button("Close");
        closeBtn.setStyle(
                "-fx-background-color: #E74C3C;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 8;"
        );

        VBox layout = new VBox(20, icon, msg, closeBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle(
                "-fx-padding: 25;" +
                        "-fx-background-color: #FDEDEC;" +
                        "-fx-background-radius: 15;"
        );

        Scene scene = new Scene(layout, 350, 220);
        popup.setScene(scene);
        popup.show();

        closeBtn.setOnAction(e -> popup.close());
    }

    private boolean testMicrophone() {
        try {
            AudioFormat format = new AudioFormat(44100, 16, 1, true, true);
            DataLine.Info info = new DataLine.Info(TargetDataLine.class, format);

            if (!AudioSystem.isLineSupported(info)) {
                return false;
            }

            TargetDataLine line = (TargetDataLine) AudioSystem.getLine(info);
            line.open(format);
            line.start();
            line.stop();
            line.close();

            return true;

        } catch (Exception e) {
            return false;
        }
    }

    private void showMicPermissionGuide() {

        Stage popup = new Stage();

        Label icon = new Label("🎤");
        icon.setStyle("-fx-font-size: 40px;");

        Label msg = new Label(
                "Microphone access is blocked.\n\n" +
                        "Go to:\n" +
                        "Settings → Privacy → Microphone\n" +
                        "Enable 'Allow desktop apps'"
        );

        msg.setWrapText(true);
        msg.setStyle("-fx-font-size: 14px;");

        Button close = new Button("Close");
        close.setStyle("-fx-background-color: #E74C3C; -fx-text-fill: white;");

        VBox layout = new VBox(20, icon, msg, close);
        layout.setAlignment(Pos.CENTER);
        layout.setStyle("-fx-padding: 25; -fx-background-color: #FDEDEC;");

        popup.setScene(new Scene(layout, 400, 250));
        popup.show();

        close.setOnAction(e -> popup.close());
    }

    private void showSubjects(Stage stage, String examType) {
        // If user already started another exam type
        if (!selectedExamType.isEmpty() && !selectedExamType.equals(examType)) {
            Alert alert = new Alert(Alert.AlertType.ERROR);
            alert.setTitle("Exam Restriction");
            alert.setHeaderText(null);
            alert.setContentText("You already started " + selectedExamType + " exam.\nYou cannot switch to " + examType + ".");
            alert.showAndWait();
            return;
        }


        Label label = new Label("Selected Exam: " + examType);
        Label subjectLabel = new Label("Select Subject");
        Button backBtn = new Button("Back");
        backBtn.setOnAction(e -> showDashboard(stage));


        Button sub1 = new Button();
        Button sub2 = new Button();
        Button sub3 = new Button();
        Button sub4 = new Button();

        if (examType.equals("Engineering")) {
            sub1.setText("Maths");
            sub2.setText("Physics");
            sub3.setText("Chemistry");
            sub4.setText("Computer Science");
        } else if (examType.equals("UPSC")) {
            sub1.setText("History");
            sub2.setText("Polity");
            sub3.setText("Geography");
            sub4.setText("Economy");
        } else if (examType.equals("SSC")) {
            sub1.setText("Reasoning");
            sub2.setText("Quantitative Aptitude");
            sub3.setText("English");
            sub4.setText("General Awareness");
        } else {
            sub1.setText("Maths");
            sub2.setText("Science");
            sub3.setText("English");
            sub4.setText("Social Science");
        }
        // 👇 ADD HERE (after the entire if-else block)
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        sub1.setOnAction(e -> showTermsAndConditions(stage, examType, sub1.getText()));
        sub2.setOnAction(e -> showTermsAndConditions(stage, examType, sub2.getText()));
        sub3.setOnAction(e -> showTermsAndConditions(stage, examType, sub3.getText()));
        sub4.setOnAction(e -> showTermsAndConditions(stage, examType, sub4.getText()));


        Button exitBtn = createExitButton(stage);

        VBox layout = new VBox(15, label, subjectLabel, sub1, sub2, sub3, sub4, backBtn, themeToggle, exitBtn);


        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
    }

    private void startExam(Stage stage, String examType, String subject) {
        // final int[] score = {0};
        long startTime = System.currentTimeMillis();
        if (selectedExamType.isEmpty()) {
            selectedExamType = examType;
        }


//        if (examGiven) {
//            showTermination(stage);
//            return;
//        }
//
//        examGiven = true;

        List<Question> questions = loadQuestions(subject);
        String[] questionStatus = new String[questions.size()];

        for (int i = 0; i < questionStatus.length; i++) {
            questionStatus[i] = "Not Attempted";
        }
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });

        Label questionLabel = new Label();
        if (darkMode) {
            questionLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;");
        } else {
            questionLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: black;");
        }

        Button backBtn = new Button("Back");
        backBtn.setOnAction(e -> showSubjects(stage, examType));

        RadioButton option1 = new RadioButton();
        RadioButton option2 = new RadioButton();
        RadioButton option3 = new RadioButton();
        RadioButton option4 = new RadioButton();

        ToggleGroup group = new ToggleGroup();
        option1.setToggleGroup(group);
        option2.setToggleGroup(group);
        option3.setToggleGroup(group);
        option4.setToggleGroup(group);

        Button nextBtn = new Button("Next");
        Button reviewBtn = new Button("Mark for Review");


        // ================= TIMER =================
        Label timerLabel = new Label("Time Left: 180 sec");
        timerLabel.setStyle("-fx-font-size: 16px; -fx-text-fill: red;");

        final int[] timeLeft = {totalTime};

        ProgressBar progressBar = new ProgressBar(0);   // 👈 ADD HERE
        progressBar.setPrefWidth(400);

        timeline = new Timeline(
                new KeyFrame(Duration.seconds(1), e -> {
                    timeLeft[0]--;
                    timerLabel.setText("Time Left: " + timeLeft[0] + " sec");

                    if (timeLeft[0] <= 0) {
                        timeline.stop();
                        showResult(stage, score[0], questions.size());
                    }

                })
        );

        timeline.setCycleCount(Timeline.INDEFINITE);
        timeline.play();

        // ==========================================

        final int[] currentIndex = {0};
        final double[] score = {0};
        final int[] correctCount = {0};
        final int[] wrongCount = {0};


        Runnable loadQuestion = () -> {
            Question q = questions.get(currentIndex[0]);
            questionLabel.setText(
                    "Question " + (currentIndex[0] + 1) + " of " + questions.size() +
                            "\n\n" + q.questionText
            );
            progressBar.setProgress(
                    (double) currentIndex[0] / questions.size()
            );


            option1.setText(q.options[0]);
            option2.setText(q.options[1]);
            option3.setText(q.options[2]);
            option4.setText(q.options[3]);
            if (darkMode) {

                questionLabel.setStyle(
                        "-fx-font-size: 16px; -fx-font-weight: bold; -fx-text-fill: white;"
                );

                option1.setStyle("-fx-text-fill: white;");
                option2.setStyle("-fx-text-fill: white;");
                option3.setStyle("-fx-text-fill: white;");
                option4.setStyle("-fx-text-fill: white;");

            }
            group.selectToggle(null);
        };

        loadQuestion.run();
        reviewBtn.setOnAction(e -> {

            questionStatus[currentIndex[0]] = "Review";

            currentIndex[0]++;

            if (currentIndex[0] < questions.size()) {
                loadQuestion.run();
            } else {
                timeline.stop();

                double percentage = ((double) score[0] / questions.size()) * 100;

                String grade;
                if (percentage >= 90) grade = "A+";
                else if (percentage >= 75) grade = "A";
                else if (percentage >= 60) grade = "B";
                else if (percentage >= 40) grade = "C";
                else grade = "Fail";

                int minutes = (totalTime - timeLeft[0]) / 60;
                int seconds = (totalTime - timeLeft[0]) % 60;

                leaderboard.add(new Player(currentUser, score[0]));
                saveLeaderboardToFile();

                examResults.putIfAbsent(examType, new HashMap<>());
                examResults.get(examType).put(subject, score[0]);


                showAnalytics(stage,
                        score[0],
                        questions.size(),
                        correctCount[0],
                        wrongCount[0],
                        percentage,   // ✅ now double
                        grade,
                        minutes,
                        seconds,
                        subject);
            }


        });


        nextBtn.setOnAction(e -> {

            RadioButton selected = (RadioButton) group.getSelectedToggle();

            if (selected != null) {
                int selectedIndex = 0;

                if (selected == option1) selectedIndex = 0;
                else if (selected == option2) selectedIndex = 1;
                else if (selected == option3) selectedIndex = 2;
                else if (selected == option4) selectedIndex = 3;

                if (selectedIndex == questions.get(currentIndex[0]).correctAnswer) {
                    score[0]++;
                    correctCount[0]++;
                } else {
                    wrongCount[0]++;
                }


            }
            if (selected != null) {
                questionStatus[currentIndex[0]] = "Attempted";
            } else {
                questionStatus[currentIndex[0]] = "Not Attempted";
            }


            currentIndex[0]++;

            if (currentIndex[0] < questions.size()) {
                loadQuestion.run();
            } else {

                timeline.stop();

                double percentage = ((double) score[0] / questions.size()) * 100;

                String grade;
                if (percentage >= 90) grade = "A+";
                else if (percentage >= 75) grade = "A";
                else if (percentage >= 60) grade = "B";
                else if (percentage >= 40) grade = "C";
                else grade = "Fail";

                int minutes = (180 - timeLeft[0]) / 60;
                int seconds = (180 - timeLeft[0]) % 60;

                // Save leaderboard
                leaderboard.add(new Player(currentUser, score[0]));
                saveLeaderboardToFile();

                examResults
                        .computeIfAbsent(selectedExamType, k -> new HashMap<>())
                        .put(subject, score[0]);


                // Show Analytics Screen
                showAnalytics(stage,
                        score[0],
                        questions.size(),
                        correctCount[0],
                        wrongCount[0],
                        percentage,
                        grade,
                        minutes,
                        seconds,
                        subject);
            }


        });
        Button exitBtn = createExitButton(stage);

        VBox layout = new VBox(15,
                timerLabel,
                questionLabel,
                option1,
                option2,
                option3,
                option4,
                nextBtn,
                reviewBtn,
                backBtn,
                themeToggle,
                exitBtn   // 👈 ADD HERE
        );


        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));

        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode().toString().equals("ESCAPE")) {
                e.consume();
            }
        });

        scene.setOnKeyPressed(e -> {
            if (e.getCode().toString().equals("PRINTSCREEN")) {
                cheatingLogs.add("Screenshot attempt at: " + LocalDateTime.now());
            }

            if (e.isAltDown() || e.isControlDown()) {
                cheatingLogs.add("Suspicious key pressed at: " + LocalDateTime.now());
                e.consume();
            }
        });
        final int[] warningCount = {0};

        stage.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                warningCount[0]++;
                cheatingLogs.add("Window switched at: " + LocalDateTime.now());

                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setTitle("Warning!");
                alert.setHeaderText(null);
                alert.setContentText("Warning " + warningCount[0] + "/3\nDo not switch window!");
                alert.showAndWait();

                if (warningCount[0] >= 3) {
                    timeline.stop();
                    showTermination(stage);
                }
            }
        });



        // Prevent minimize during exam
        stage.iconifiedProperty().addListener((obs, wasMinimized, isNowMinimized) -> {
            if (isNowMinimized) {
                stage.setIconified(false);   // immediately restore
            }
        });


        // ================= PROCTORING =================


        scene.setOnKeyPressed(e -> {
            if (e.isAltDown() || e.isControlDown()) {
                cheatingLogs.add("Suspicious key pressed at: " + LocalDateTime.now());
                e.consume();
            }
        });


        scene.setOnMouseExited(e ->
                cheatingLogs.add("Mouse exited at: " + LocalDateTime.now())
        );

        //
        // final int[] warningCount = {0};

        stage.focusedProperty().addListener((obs, oldVal, newVal) -> {
            if (!newVal) {
                warningCount[0]++;
                cheatingLogs.add("Window switched at: " + LocalDateTime.now());

                if (warningCount[0] >= 3) {
                    timeline.stop();
                    showTermination(stage);
                }
            }
        });

        // ==============================================


    }


    private void showTermination(Stage stage) {
        examGiven = false;


        Label label = new Label("Exam Terminated!\n\nCheating Logs:\n" + String.join("\n", cheatingLogs));

        label.setStyle("-fx-font-size: 18px; -fx-text-fill: red;");
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        VBox layout = new VBox(20, label, themeToggle);
        layout.setAlignment(Pos.CENTER);

        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
    }

    private void showResult(Stage stage, double score, int total) {

        double percentage = (score * 100.0) / total;
        String grade;
        String message;

        if (percentage >= 90) {
            grade = "A+";
            message = "Outstanding!";
        } else if (percentage >= 75) {
            grade = "A";
            message = "Excellent Work!";
        } else if (percentage >= 60) {
            grade = "B";
            message = "Very Good!";
        } else if (percentage >= 40) {
            grade = "C";
            message = "Good Effort!";
        } else {
            grade = "F";
            message = "Keep Practicing!";
        }

        Label resultLabel = new Label(
                "🎓 Exam Finished!\n\n" +
                        "Score: " + score + " / " + total + "\n" +
                        "Percentage: " + String.format("%.2f", percentage) + "%\n" +
                        "Grade: " + grade + "\n\n" +
                        message
        );
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        resultLabel.setStyle("-fx-font-size: 18px; -fx-text-fill: green;");
        resultLabel.setAlignment(Pos.CENTER);

        Button leaderboardBtn = new Button("View Leaderboard");

        leaderboardBtn.setOnAction(e -> showLeaderboard(stage));

        Button exitBtn = createExitButton(stage);

        VBox layout = new VBox(20, resultLabel, leaderboardBtn, exitBtn, themeToggle);

        layout.setAlignment(Pos.CENTER);
        stopRecording();

        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
    }

    private List<Question> loadQuestions(String subject) {

        List<Question> list = new ArrayList<>();

        if (subject.equals("Maths")) {

            list.add(new Question("What is 5 + 7?",
                    new String[]{"10", "12", "14", "15"}, 1));

            list.add(new Question("Square root of 144?",
                    new String[]{"10", "11", "12", "13"}, 2));

            list.add(new Question("Value of 2^5?",
                    new String[]{"16", "32", "64", "8"}, 1));

            list.add(new Question("What is 15 % 4?",
                    new String[]{"1", "2", "3", "4"}, 2));

            list.add(new Question("Derivative of x^2?",
                    new String[]{"x", "2x", "x^2", "1"}, 1));

            list.add(new Question("10 factorial equals?",
                    new String[]{"3628800", "720", "5040", "120"}, 0));

            list.add(new Question("If x=3, x^3=?",
                    new String[]{"9", "6", "27", "12"}, 2));

            list.add(new Question("Area of circle formula?",
                    new String[]{"2πr", "πr^2", "πd", "r^2"}, 1));

            list.add(new Question("What is 100/25?",
                    new String[]{"2", "4", "5", "10"}, 1));

            list.add(new Question("LCM of 4 and 6?",
                    new String[]{"12", "8", "10", "24"}, 0));
        } else if (subject.equals("Physics")) {

            list.add(new Question("Unit of Force?",
                    new String[]{"Newton", "Joule", "Watt", "Pascal"}, 0));

            list.add(new Question("Speed of light?",
                    new String[]{"3x10^8", "3x10^6", "3x10^5", "None"}, 0));

            list.add(new Question("Formula of velocity?",
                    new String[]{"d/t", "m/a", "f/m", "None"}, 0));

            list.add(new Question("Unit of Energy?",
                    new String[]{"Watt", "Newton", "Joule", "Ampere"}, 2));

            list.add(new Question("Acceleration formula?",
                    new String[]{"v/t", "t/v", "d*t", "None"}, 0));

            list.add(new Question("Ohm's Law?",
                    new String[]{"V=IR", "P=VI", "F=ma", "None"}, 0));

            list.add(new Question("Unit of Power?",
                    new String[]{"Watt", "Joule", "Newton", "Volt"}, 0));

            list.add(new Question("SI unit of pressure?",
                    new String[]{"Pascal", "Bar", "Newton", "Joule"}, 0));

            list.add(new Question("Gravity on Earth?",
                    new String[]{"9.8", "10", "8.9", "12"}, 0));

            list.add(new Question("Momentum formula?",
                    new String[]{"mv", "ma", "m/v", "None"}, 0));
        } else if (subject.equals("Computer Science")) {

            list.add(new Question("Java is?",
                    new String[]{"Language", "OS", "Hardware", "Browser"}, 0));

            list.add(new Question("OOP stands for?",
                    new String[]{"Object Oriented Programming", "Open OS", "Option Operation Program", "None"}, 0));

            list.add(new Question("Keyword to inherit class?",
                    new String[]{"this", "extends", "super", "import"}, 1));

            list.add(new Question("Array index starts from?",
                    new String[]{"0", "1", "-1", "2"}, 0));

            list.add(new Question("JVM stands for?",
                    new String[]{"Java Virtual Machine", "Java Variable Method", "None", "Joint VM"}, 0));

            list.add(new Question("HTML is used for?",
                    new String[]{"Structure", "Styling", "Database", "Security"}, 0));

            list.add(new Question("SQL is used for?",
                    new String[]{"Database", "AI", "Game", "Hardware"}, 0));

            list.add(new Question("Binary of 5?",
                    new String[]{"101", "110", "100", "111"}, 0));

            list.add(new Question("Loop example?",
                    new String[]{"for", "class", "int", "void"}, 0));

            list.add(new Question("Encapsulation means?",
                    new String[]{"Data hiding", "Inheritance", "Polymorphism", "None"}, 0));
        } else if (subject.equals("Chemistry")) {

            list.add(new Question("Chemical formula of Water?",
                    new String[]{"H2O", "CO2", "O2", "NaCl"}, 0));

            list.add(new Question("Atomic number of Carbon?",
                    new String[]{"6", "8", "12", "14"}, 0));

            list.add(new Question("pH value less than 7 indicates?",
                    new String[]{"Acidic", "Basic", "Neutral", "Salt"}, 0));

            list.add(new Question("Which metal is liquid at room temperature?",
                    new String[]{"Mercury", "Iron", "Gold", "Copper"}, 0));

            list.add(new Question("NaCl is commonly known as?",
                    new String[]{"Salt", "Sugar", "Baking Soda", "Vinegar"}, 0));

            list.add(new Question("Which gas is used in fire extinguishers?",
                    new String[]{"Carbon Dioxide", "Oxygen", "Nitrogen", "Hydrogen"}, 0));

            list.add(new Question("Chemical symbol of Sodium?",
                    new String[]{"Na", "So", "S", "Sn"}, 0));

            list.add(new Question("Which acid is present in lemon?",
                    new String[]{"Citric Acid", "Hydrochloric Acid", "Sulphuric Acid", "Nitric Acid"}, 0));

            list.add(new Question("Which element is used in pencil lead?",
                    new String[]{"Graphite", "Iron", "Helium", "Zinc"}, 0));

            list.add(new Question("Which gas is essential for breathing?",
                    new String[]{"Oxygen", "Hydrogen", "Carbon Monoxide", "Methane"}, 0));
        } else if (subject.equals("History")) {

            list.add(new Question("Who was the first President of India?",
                    new String[]{"Dr Rajendra Prasad", "Nehru", "Gandhi", "Patel"}, 0));

            list.add(new Question("1857 revolt is also known as?",
                    new String[]{"First War of Independence", "Civil War", "World War", "None"}, 0));

            list.add(new Question("Who founded Maurya Empire?",
                    new String[]{"Chandragupta Maurya", "Ashoka", "Akbar", "Shivaji"}, 0));

            list.add(new Question("Who built Taj Mahal?",
                    new String[]{"Shah Jahan", "Akbar", "Aurangzeb", "Babur"}, 0));

            list.add(new Question("Quit India Movement started in?",
                    new String[]{"1942", "1930", "1919", "1947"}, 0));

            list.add(new Question("Father of Nation?",
                    new String[]{"Mahatma Gandhi", "Nehru", "Bose", "Patel"}, 0));

            list.add(new Question("Who was first PM of India?",
                    new String[]{"Jawaharlal Nehru", "Rajendra Prasad", "Indira Gandhi", "Modi"}, 0));

            list.add(new Question("Battle of Plassey year?",
                    new String[]{"1757", "1857", "1947", "1761"}, 0));

            list.add(new Question("Indian Constitution adopted in?",
                    new String[]{"1950", "1947", "1942", "1935"}, 0));

            list.add(new Question("Capital of Mughal Empire?",
                    new String[]{"Delhi", "Agra", "Lucknow", "Jaipur"}, 0));
        } else if (subject.equals("Polity")) {

            list.add(new Question("Indian Constitution borrowed from?",
                    new String[]{"Multiple Countries", "USA Only", "UK Only", "France"}, 0));

            list.add(new Question("Article 21 relates to?",
                    new String[]{"Right to Life", "Freedom", "Equality", "Religion"}, 0));

            list.add(new Question("Lok Sabha members are elected for?",
                    new String[]{"5 years", "4 years", "6 years", "3 years"}, 0));

            list.add(new Question("President is elected by?",
                    new String[]{"Electoral College", "Public", "PM", "Governor"}, 0));

            list.add(new Question("Fundamental Rights are in which part?",
                    new String[]{"Part III", "Part I", "Part V", "Part X"}, 0));

            list.add(new Question("Rajya Sabha is?",
                    new String[]{"Upper House", "Lower House", "Court", "Assembly"}, 0));

            list.add(new Question("Emergency provision in which article?",
                    new String[]{"352", "356", "360", "370"}, 0));

            list.add(new Question("Finance Commission is formed every?",
                    new String[]{"5 years", "10 years", "3 years", "1 year"}, 0));

            list.add(new Question("Governor appointed by?",
                    new String[]{"President", "PM", "CM", "Chief Justice"}, 0));

            list.add(new Question("Supreme Court located in?",
                    new String[]{"New Delhi", "Mumbai", "Chennai", "Kolkata"}, 0));
        } else if (subject.equals("Geography")) {

            list.add(new Question("Which is the longest river in the world?",
                    new String[]{"Nile", "Amazon", "Ganga", "Yangtze"}, 0));

            list.add(new Question("Which is the largest desert in the world?",
                    new String[]{"Sahara", "Thar", "Gobi", "Arabian"}, 0));

            list.add(new Question("Which layer of Earth is the outermost?",
                    new String[]{"Crust", "Mantle", "Core", "Lithosphere"}, 0));

            list.add(new Question("Tropic of Cancer passes through how many Indian states?",
                    new String[]{"8", "5", "6", "10"}, 0));

            list.add(new Question("Capital of Australia?",
                    new String[]{"Canberra", "Sydney", "Melbourne", "Perth"}, 0));

            list.add(new Question("Which ocean is the largest?",
                    new String[]{"Pacific", "Indian", "Atlantic", "Arctic"}, 0));

            list.add(new Question("Mount Everest is located in?",
                    new String[]{"Nepal", "India", "China", "Bhutan"}, 0));

            list.add(new Question("Which soil is best for cotton cultivation?",
                    new String[]{"Black Soil", "Red Soil", "Alluvial Soil", "Laterite Soil"}, 0));

            list.add(new Question("Which continent is known as Dark Continent?",
                    new String[]{"Africa", "Asia", "Europe", "Australia"}, 0));

            list.add(new Question("River Ganga originates from?",
                    new String[]{"Gangotri Glacier", "Yamunotri", "Kedarnath", "Badrinath"}, 0));
        } else if (subject.equals("Reasoning")) {

            list.add(new Question("Next number: 2,4,8,16?",
                    new String[]{"32", "24", "18", "30"}, 0));

            list.add(new Question("Mirror image of LEFT?",
                    new String[]{"TFEL", "LEFT", "LFE T", "ELTF"}, 0));

            list.add(new Question("Odd one out?",
                    new String[]{"Car", "Bike", "Bus", "Apple"}, 3));

            list.add(new Question("If CAT=3, DOG=?",
                    new String[]{"3", "4", "5", "2"}, 0));

            list.add(new Question("5 + 3 x 2 = ?",
                    new String[]{"11", "16", "10", "13"}, 0));

            list.add(new Question("Opposite of Hot?",
                    new String[]{"Cold", "Warm", "Heat", "Sun"}, 0));

            list.add(new Question("Clock 3:00 angle?",
                    new String[]{"90", "60", "120", "30"}, 0));

            list.add(new Question("Coding: A=1, B=2. C=?",
                    new String[]{"3", "4", "5", "2"}, 0));

            list.add(new Question("Odd: 2,4,6,9?",
                    new String[]{"9", "4", "6", "2"}, 0));

            list.add(new Question("Square of 12?",
                    new String[]{"144", "121", "132", "154"}, 0));
        } else if (subject.equals("Quantitative Aptitude")) {

            list.add(new Question("What is 25% of 200?",
                    new String[]{"40", "50", "60", "75"}, 1));

            list.add(new Question("If x + 5 = 12, x = ?",
                    new String[]{"5", "6", "7", "8"}, 2));

            list.add(new Question("What is the square of 15?",
                    new String[]{"225", "215", "205", "235"}, 0));

            list.add(new Question("Simple Interest on ₹1000 at 10% for 2 years?",
                    new String[]{"200", "150", "100", "250"}, 0));

            list.add(new Question("What is 3/4 of 80?",
                    new String[]{"60", "65", "55", "70"}, 0));

            list.add(new Question("If 5 workers complete work in 10 days, 1 worker will take?",
                    new String[]{"50 days", "40 days", "30 days", "20 days"}, 0));

            list.add(new Question("What is the cube of 4?",
                    new String[]{"64", "16", "32", "48"}, 0));

            list.add(new Question("Find LCM of 12 and 15?",
                    new String[]{"60", "30", "45", "75"}, 0));

            list.add(new Question("Profit if CP=100 and SP=120?",
                    new String[]{"20", "25", "15", "30"}, 0));

            list.add(new Question("Average of 10, 20, 30?",
                    new String[]{"20", "25", "15", "30"}, 0));
        } else if (subject.equals("General Awareness")) {

            list.add(new Question("Who is known as Father of Indian Constitution?",
                    new String[]{"Dr B.R. Ambedkar", "Gandhi", "Nehru", "Patel"}, 0));

            list.add(new Question("Which planet is known as Red Planet?",
                    new String[]{"Mars", "Venus", "Jupiter", "Saturn"}, 0));

            list.add(new Question("National animal of India?",
                    new String[]{"Tiger", "Lion", "Elephant", "Peacock"}, 0));

            list.add(new Question("Which vitamin is obtained from sunlight?",
                    new String[]{"Vitamin D", "Vitamin A", "Vitamin C", "Vitamin B"}, 0));

            list.add(new Question("Currency of Japan?",
                    new String[]{"Yen", "Dollar", "Euro", "Peso"}, 0));

            list.add(new Question("Who wrote National Anthem of India?",
                    new String[]{"Rabindranath Tagore", "Bankim Chandra", "Nehru", "Gandhi"}, 0));

            list.add(new Question("Largest democracy in the world?",
                    new String[]{"India", "USA", "UK", "China"}, 0));

            list.add(new Question("ISRO headquarters located in?",
                    new String[]{"Bengaluru", "Delhi", "Mumbai", "Chennai"}, 0));

            list.add(new Question("Which gas is most abundant in atmosphere?",
                    new String[]{"Nitrogen", "Oxygen", "Hydrogen", "Carbon Dioxide"}, 0));

            list.add(new Question("How many continents are there?",
                    new String[]{"7", "5", "6", "8"}, 0));
        } else if (subject.equals("English")) {

            list.add(new Question("Synonym of Brave?",
                    new String[]{"Courageous", "Coward", "Weak", "Fearful"}, 0));

            list.add(new Question("Antonym of Honest?",
                    new String[]{"Dishonest", "Truthful", "Kind", "Loyal"}, 0));

            list.add(new Question("Choose correct spelling:",
                    new String[]{"Environment", "Enviroment", "Envirnment", "Enviromentt"}, 0));

            list.add(new Question("Identify noun:",
                    new String[]{"Book", "Run", "Quickly", "Fast"}, 0));

            list.add(new Question("Past tense of 'go'?",
                    new String[]{"Went", "Gone", "Going", "Go"}, 0));

            list.add(new Question("Choose correct article: ___ apple",
                    new String[]{"An", "A", "The", "No article"}, 0));

            list.add(new Question("Opposite of 'Early'?",
                    new String[]{"Late", "Soon", "Fast", "Quick"}, 0));

            list.add(new Question("Adjective example:",
                    new String[]{"Beautiful", "Walk", "Eat", "Play"}, 0));

            list.add(new Question("Plural of 'Mouse'?",
                    new String[]{"Mice", "Mouses", "Mouse", "Mous"}, 0));

            list.add(new Question("Choose correct sentence:",
                    new String[]{"She is going to school.", "She going school.", "She go school.", "She goes to school yesterday."}, 0));
        } else if (subject.equals("Economy")) {

            list.add(new Question("What does GDP stand for?",
                    new String[]{"Gross Domestic Product", "Gross Development Product", "General Domestic Production", "Gross Demand Product"}, 0));

            list.add(new Question("RBI stands for?",
                    new String[]{"Reserve Bank of India", "Rural Bank of India", "Regional Bank of India", "Revenue Bank of India"}, 0));

            list.add(new Question("Which sector includes agriculture?",
                    new String[]{"Primary Sector", "Secondary Sector", "Tertiary Sector", "Quaternary Sector"}, 0));

            list.add(new Question("Inflation means?",
                    new String[]{"Rise in general price level", "Decrease in prices", "Increase in production", "Increase in employment"}, 0));

            list.add(new Question("Fiscal deficit refers to?",
                    new String[]{"Excess of expenditure over revenue", "Increase in exports", "Decrease in imports", "Budget surplus"}, 0));

            list.add(new Question("Which body prepares Union Budget?",
                    new String[]{"Ministry of Finance", "RBI", "NITI Aayog", "SEBI"}, 0));

            list.add(new Question("GST stands for?",
                    new String[]{"Goods and Services Tax", "General Sales Tax", "Government Service Tax", "Gross Sales Tax"}, 0));

            list.add(new Question("Which is not a direct tax?",
                    new String[]{"GST", "Income Tax", "Corporate Tax", "Wealth Tax"}, 0));

            list.add(new Question("SEBI regulates?",
                    new String[]{"Stock Market", "Bank Loans", "Agriculture", "Education"}, 0));

            list.add(new Question("Repo Rate is decided by?",
                    new String[]{"RBI", "Finance Minister", "Parliament", "SEBI"}, 0));
        } else if (subject.equals("Science")) {

            list.add(new Question("Chemical formula of Carbon Dioxide?",
                    new String[]{"CO2", "O2", "H2O", "NaCl"}, 0));

            list.add(new Question("Unit of Force?",
                    new String[]{"Newton", "Joule", "Watt", "Volt"}, 0));

            list.add(new Question("Photosynthesis occurs in?",
                    new String[]{"Leaves", "Roots", "Stem", "Flower"}, 0));

            list.add(new Question("Human heart has how many chambers?",
                    new String[]{"4", "3", "2", "5"}, 0));

            list.add(new Question("Speed of light?",
                    new String[]{"3×10^8 m/s", "3×10^6 m/s", "3×10^5 m/s", "None"}, 0));

            list.add(new Question("Which vitamin is from sunlight?",
                    new String[]{"Vitamin D", "Vitamin A", "Vitamin C", "Vitamin B"}, 0));

            list.add(new Question("Blood is pumped by?",
                    new String[]{"Heart", "Brain", "Lungs", "Kidney"}, 0));

            list.add(new Question("Water boils at?",
                    new String[]{"100°C", "90°C", "80°C", "120°C"}, 0));

            list.add(new Question("Electric current unit?",
                    new String[]{"Ampere", "Volt", "Watt", "Ohm"}, 0));

            list.add(new Question("Which gas do plants release?",
                    new String[]{"Oxygen", "Carbon Dioxide", "Nitrogen", "Hydrogen"}, 0));
        } else if (subject.equals("Maths")) {

            list.add(new Question("What is 12 × 8?",
                    new String[]{"96", "88", "108", "92"}, 0));

            list.add(new Question("Square root of 169?",
                    new String[]{"11", "12", "13", "14"}, 2));

            list.add(new Question("What is 15% of 200?",
                    new String[]{"25", "30", "35", "40"}, 1));

            list.add(new Question("Area of rectangle formula?",
                    new String[]{"l × b", "2πr", "πr²", "l + b"}, 0));

            list.add(new Question("Value of 5²?",
                    new String[]{"10", "15", "20", "25"}, 3));

            list.add(new Question("HCF of 18 and 24?",
                    new String[]{"6", "8", "12", "4"}, 0));

            list.add(new Question("Perimeter of square formula?",
                    new String[]{"4a", "a²", "2a", "a³"}, 0));

            list.add(new Question("What is 144 ÷ 12?",
                    new String[]{"10", "11", "12", "13"}, 2));

            list.add(new Question("What is 3³?",
                    new String[]{"9", "18", "27", "6"}, 2));

            list.add(new Question("LCM of 4 and 5?",
                    new String[]{"20", "10", "15", "25"}, 0));
        } else if (subject.equals("Social Science")) {

            list.add(new Question("Capital of India?",
                    new String[]{"New Delhi", "Mumbai", "Chennai", "Kolkata"}, 0));

            list.add(new Question("Father of Nation?",
                    new String[]{"Mahatma Gandhi", "Nehru", "Bose", "Patel"}, 0));

            list.add(new Question("Indian Constitution adopted in?",
                    new String[]{"1950", "1947", "1942", "1960"}, 0));

            list.add(new Question("Largest continent?",
                    new String[]{"Asia", "Africa", "Europe", "Australia"}, 0));

            list.add(new Question("National currency of India?",
                    new String[]{"Rupee", "Dollar", "Euro", "Yen"}, 0));

            list.add(new Question("Who was first PM of India?",
                    new String[]{"Jawaharlal Nehru", "Gandhi", "Patel", "Ambedkar"}, 0));

            list.add(new Question("Which river is longest in India?",
                    new String[]{"Ganga", "Yamuna", "Godavari", "Narmada"}, 0));

            list.add(new Question("India became independent in?",
                    new String[]{"1947", "1950", "1930", "1962"}, 0));

            list.add(new Question("Who wrote National Anthem?",
                    new String[]{"Rabindranath Tagore", "Bankim Chandra", "Gandhi", "Nehru"}, 0));

            list.add(new Question("Parliament located in?",
                    new String[]{"New Delhi", "Mumbai", "Chennai", "Bengaluru"}, 0));
        } else if (subject.equals("English")) {

            list.add(new Question("Synonym of 'Happy'?",
                    new String[]{"Joyful", "Sad", "Angry", "Tired"}, 0));

            list.add(new Question("Antonym of 'Big'?",
                    new String[]{"Small", "Large", "Huge", "Giant"}, 0));

            list.add(new Question("Plural of 'Child'?",
                    new String[]{"Children", "Childs", "Childes", "Childer"}, 0));

            list.add(new Question("Past tense of 'eat'?",
                    new String[]{"Ate", "Eat", "Eaten", "Eating"}, 0));

            list.add(new Question("Choose correct article: ___ apple",
                    new String[]{"An", "A", "The", "No article"}, 0));

            list.add(new Question("Identify noun:",
                    new String[]{"Book", "Run", "Quickly", "Fast"}, 0));

            list.add(new Question("Adjective example?",
                    new String[]{"Beautiful", "Run", "Play", "Eat"}, 0));

            list.add(new Question("Opposite of 'Cold'?",
                    new String[]{"Hot", "Cool", "Warm", "Freeze"}, 0));

            list.add(new Question("Correct spelling?",
                    new String[]{"Success", "Sucess", "Sucses", "Succes"}, 0));

            list.add(new Question("Pronoun example?",
                    new String[]{"He", "Table", "Chair", "Road"}, 0));
        }


        Collections.shuffle(list);   // 🔥 RANDOM ORDER EVERY TIME

        return list;
    }

    private void showLeaderboard(Stage stage) {

        VBox layout = new VBox(20);
        layout.setAlignment(Pos.TOP_CENTER);
        layout.setPadding(new Insets(40));
        layout.setStyle(backgroundStyle());

        // ===== TITLE =====
        Label crown = new Label("👑 TOP 10 LEADERBOARD 👑");
        crown.setStyle("-fx-font-size: 28px; -fx-font-weight: bold; -fx-text-fill: #ff6600;");

        Label subtitle = new Label("🏆 Excellence Hall of Fame 🏆");
        subtitle.setStyle("-fx-font-size: 16px; -fx-text-fill: #444;");

        layout.getChildren().addAll(crown, subtitle);

        // ===== SORT SCORES =====
        leaderboard.sort((a, b) -> Double.compare(b.score, a.score));
        int totalParticipants = leaderboard.size();
        int limit = Math.min(10, totalParticipants);

// 🔥 FIND CURRENT USER RANK


        // ===== FIND CURRENT USER RANK =====
        int currentUserRank = -1;

        for (int i = 0; i < totalParticipants; i++) {
            if (leaderboard.get(i).name.equals(currentUser)) {
                currentUserRank = i + 1;
                break;
            }
        }

// ===== DISPLAY TOP 10 =====
        for (int i = 0; i < limit; i++) {

            Player player = leaderboard.get(i);
            int rank = i + 1;

            String medal;
            String style =
                    "-fx-font-size: 16px;" +
                            "-fx-padding: 8 20 8 20;" +
                            "-fx-background-radius: 20;" +
                            "-fx-text-fill: black;" +
                            "-fx-font-weight: bold;";

            if (rank == 1) {
                medal = "👑 ";
                style += "-fx-background-color: gold;";
            } else if (rank == 2) {
                medal = "🥈 ";
                style += "-fx-background-color: silver;";
            } else if (rank == 3) {
                medal = "🥉 ";
                style += "-fx-background-color: #cd7f32;";
            } else {
                medal = "⭐ ";
                style += "-fx-background-color: #fff5e6;";
            }

            // 🔥 Highlight Current User
            if (player.name.equals(currentUser)) {
                style += "-fx-border-color: red; -fx-border-width: 3;";
            }

            Label userScore = new Label(
                    medal + "Rank " + rank + "  |  " +
                            player.name + "  →  " +
                            String.format("%.2f", player.score)
            );

            userScore.setStyle(style);

            // 🔥 Rank Movement
            int previousRank = previousRanks.getOrDefault(player.name, rank);
            int movement = previousRank - rank;

            if (movement > 0) {
                userScore.setText(userScore.getText() + "  ↑ +" + movement);
            } else if (movement < 0) {
                userScore.setText(userScore.getText() + "  ↓ " + movement);
            }

            previousRanks.put(player.name, rank);

            layout.getChildren().add(userScore);

            // 🔥 Crown Animation for Rank 1
            if (rank == 1) {
                ScaleTransition st = new ScaleTransition(Duration.seconds(1), userScore);
                st.setFromX(1);
                st.setToX(1.1);
                st.setFromY(1);
                st.setToY(1.1);
                st.setCycleCount(Animation.INDEFINITE);
                st.setAutoReverse(true);
                st.play();
            }
        }
        if (currentUserRank != -1) {

            double percentile =
                    ((double) (totalParticipants - currentUserRank) / totalParticipants) * 100;

            Label percentileLabel = new Label(
                    "🎯 Your Percentile: " + String.format("%.2f", percentile) + "%"
            );

            percentileLabel.setStyle(
                    "-fx-font-size: 16px;" +
                            "-fx-font-weight: bold;" +
                            "-fx-text-fill: black;"
            );

            layout.getChildren().add(percentileLabel);
        }


        // 🔥 If current user is NOT in top 10, show their rank separately
        if (currentUserRank > 10) {

            Label yourRankLabel = new Label(
                    "\n⭐ Your Rank: " + currentUserRank +
                            "  |  Score: " +
                            String.format("%.2f",
                                    leaderboard.get(currentUserRank - 1).score)
            );

            yourRankLabel.setStyle(
                    "-fx-font-size:16px;" +
                            "-fx-padding:10 20 10 20;" +
                            "-fx-background-color: #ffe0b2;" +
                            "-fx-background-radius:20;" +
                            "-fx-text-fill:black;" +
                            "-fx-font-weight:bold;"
            );

            layout.getChildren().add(yourRankLabel);
        }


        // ===== PARTICIPANTS INFO =====
        Label totalLabel = new Label("Total Participants: " + totalParticipants);
        totalLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: #333;");

        layout.getChildren().add(totalLabel);

        // ===== BUTTONS =====
        Button resultBtn = new Button("📊 View Final Result");
        Button backBtn = new Button("🏠 Back to Dashboard");
        Button exitBtn = new Button("❌ Exit");

        resultBtn.setPrefWidth(220);
        backBtn.setPrefWidth(220);
        exitBtn.setPrefWidth(220);

        resultBtn.setStyle("-fx-background-color: #ff9800; -fx-text-fill: black; -fx-font-weight: bold;");
        backBtn.setStyle("-fx-background-color: #f57c00; -fx-text-fill: black; -fx-font-weight: bold;");
        exitBtn.setStyle("-fx-background-color: #d32f2f; -fx-text-fill: black; -fx-font-weight: bold;");


        resultBtn.setOnAction(e -> {
            if (!selectedExamType.isEmpty()) {
                showFinalExamResult(stage, selectedExamType);
            } else {
                Alert alert = new Alert(Alert.AlertType.INFORMATION);
                alert.setTitle("No Exam");
                alert.setHeaderText(null);
                alert.setContentText("No exam result available.");
                alert.showAndWait();
            }
        });
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;
            showLeaderboard(stage);
        });


        backBtn.setOnAction(e -> showDashboard(stage));

        exitBtn.setOnAction(e -> handleExit(stage));

        // Put buttons in HBox
        HBox buttonBox = new HBox(30, resultBtn, backBtn, exitBtn, themeToggle);
        buttonBox.setAlignment(Pos.CENTER);
        buttonBox.setPadding(new Insets(30, 0, 0, 0));

        layout.getChildren().add(buttonBox);

        ScrollPane scrollPane = new ScrollPane(layout);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: transparent;");

        Scene scene = new Scene(scrollPane);

        stage.setScene(scene);
        enableFullScreen(stage);
        stage.show();

    }

    private void showFinalExamResult(Stage stage, String examType) {
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        VBox layout = new VBox(10, themeToggle);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));

        Label title = new Label("📊 Final Result - " + examType);
        title.setStyle("-fx-font-size: 20px; -fx-font-weight: bold;");

        layout.getChildren().add(title);

        Map<String, Double> subjectScores = examResults.get(examType);

        if (subjectScores == null || subjectScores.isEmpty()) {
            layout.getChildren().add(new Label("No subjects attempted."));
        } else {

            double totalScore = 0;
            int totalSubjects = subjectScores.size();

            for (Map.Entry<String, Double> entry : subjectScores.entrySet()) {

                String subject = entry.getKey();
                double subjectScore = entry.getValue();

                totalScore += subjectScore;

                Label subjectLabel = new Label(
                        subject + " : " + String.format("%.2f", subjectScore)
                );

                layout.getChildren().add(subjectLabel);
            }

            double overallPercentage = (totalScore / (totalSubjects * 10)) * 100;

            Label overallLabel = new Label(
                    "\nOverall Percentage: " + String.format("%.2f", overallPercentage) + "%"
            );

            overallLabel.setStyle("-fx-font-size: 16px; -fx-font-weight: bold;");

            layout.getChildren().add(overallLabel);
        }

        Button dashboardBtn = new Button("Back to Dashboard");
        dashboardBtn.setOnAction(e -> showDashboard(stage));

        layout.getChildren().add(dashboardBtn);

        Scene scene = new Scene(layout);
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
    }


    private ArrayList<Question> getQuestions(String subject) {

        ArrayList<Question> list = new ArrayList<>();

        if (subject.equals("Maths")) {

            list.add(new Question("2 + 2 = ?", new String[]{"3", "4", "5", "6"}, 1));
            list.add(new Question("5 * 3 = ?", new String[]{"15", "20", "10", "8"}, 0));
            list.add(new Question("Square root of 81?", new String[]{"7", "8", "9", "6"}, 2));
            list.add(new Question("10 / 2 = ?", new String[]{"3", "4", "5", "6"}, 2));
            list.add(new Question("12 - 5 = ?", new String[]{"6", "7", "8", "9"}, 1));
            list.add(new Question("3^2 = ?", new String[]{"6", "9", "12", "3"}, 1));
            list.add(new Question("7 + 8 = ?", new String[]{"14", "15", "16", "13"}, 1));
            list.add(new Question("100 / 10 = ?", new String[]{"20", "5", "10", "15"}, 2));
            list.add(new Question("15 % 4 = ?", new String[]{"2", "3", "4", "1"}, 1));
            list.add(new Question("LCM of 2 & 3?", new String[]{"5", "6", "4", "3"}, 1));
        }

        // You can add Physics, Chemistry etc here same way

        return list;
    }

    class Player {
        String name;
        double score;

        Player(String name, double score) {
            this.name = name;
            this.score = score;
        }
    }

    private void saveLeaderboardToFile() {
        try {
            PrintWriter writer = new PrintWriter("leaderboard.txt");

            for (Player p : leaderboard) {
                writer.println(p.name + "," + p.score);
            }

            writer.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void loadLeaderboardFromFile() {

        leaderboard.clear();

        try {
            File file = new File("leaderboard.txt");

            if (!file.exists()) return;

            Scanner sc = new Scanner(file);

            while (sc.hasNextLine()) {

                String line = sc.nextLine();
                String[] parts = line.split(",");

                String name = parts[0];
                double score = Double.parseDouble(parts[1]);


                leaderboard.add(new Player(name, score));
            }

            sc.close();

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void showAnalytics(Stage stage,
                               double score,
                               int total,
                               int correct,
                               int wrong,
                               double percentage,
                               String grade,
                               int minutes,
                               int seconds,
                               String subject) {

        Label title = new Label("🎓 Exam Finished!");
        if (darkMode) {
            title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: white;");
        } else {
            title.setStyle(titleStyle());
        }

        Label result = new Label(
                "Score: " + score + " / " + total +
                        "\nPercentage: " + String.format("%.2f", percentage) + "%" +
                        "\nGrade: " + grade +
                        "\n\nThis percentage shows your overall performance in the exam." +
                        "\nYour grade reflects your understanding level." +
                        "\nKeep practicing to improve even more!" +
                        "\n\nTime Taken: " + minutes + " min " + seconds + " sec" +
                        "\nSubject: " + subject
        );
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            showAnalytics(stage,
                    score,
                    total,
                    correct,
                    wrong,
                    percentage,
                    grade,
                    minutes,
                    seconds,
                    subject);
        });


        if (darkMode) {
            result.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");
        }

        // ===== PIE CHART =====
        PieChart pieChart = new PieChart();
        pieChart.getData().add(new PieChart.Data("Correct", correct));
        pieChart.getData().add(new PieChart.Data("Wrong", wrong));
        pieChart.setTitle("Performance Breakdown");
        if (darkMode) {
            pieChart.lookupAll(".chart-pie-label").forEach(node ->
                    node.setStyle("-fx-fill: white;")
            );
        }
        // ===== BAR CHART =====
        CategoryAxis xAxis = new CategoryAxis();
        NumberAxis yAxis = new NumberAxis();

        BarChart<String, Number> barChart = new BarChart<>(xAxis, yAxis);
        barChart.setTitle("Subject Performance");

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("Marks");
        series.getData().add(new XYChart.Data<>(subject, score));

        barChart.getData().add(series);
        if (darkMode) {
            barChart.lookupAll(".chart-pie-label").forEach(node ->
                    node.setStyle("-fx-fill: white;")
            );
        }
        Button leaderboardBtn = new Button("Go to Leaderboard");
        leaderboardBtn.setOnAction(e -> showLeaderboard(stage));


        Button finalBtn = new Button("View Final Exam Result");
        finalBtn.setOnAction(e -> showFinalExamResult(stage, selectedExamType));


        Button exitBtn = createExitButton(stage);

        VBox layout = new VBox(15,
                title,
                result,
                pieChart,
                barChart,
                leaderboardBtn,
                finalBtn,
                themeToggle,
                exitBtn
        );


        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(20));
        applyHoverEffect(leaderboardBtn);
        applyHoverEffect(finalBtn);


        Scene scene = new Scene(layout);
        if (darkMode) {

            title.setStyle("-fx-font-size: 26px; -fx-font-weight: bold; -fx-text-fill: white;");
            result.setStyle("-fx-font-size: 16px; -fx-text-fill: white;");

            pieChart.setStyle("-fx-text-fill: white;");
            barChart.setStyle("-fx-text-fill: white;");

            xAxis.setTickLabelFill(javafx.scene.paint.Color.WHITE);
            yAxis.setTickLabelFill(javafx.scene.paint.Color.WHITE);

        }
        layout.setStyle(backgroundStyle());
        applyFade(scene);

        stage.setScene(scene);
        enableFullScreen(stage);

        // ✅ Full screen like window

        stage.show();
    }

    private void showReviewPage(Stage stage) {

        Label title = new Label("⭐ Rate Our Online Exam App ⭐");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        Label subtitle = new Label("How was your experience?");
        subtitle.setStyle("-fx-font-size: 16px;");

        ToggleGroup ratingGroup = new ToggleGroup();

        RadioButton r1 = new RadioButton("⭐ 1 - Poor");
        RadioButton r2 = new RadioButton("⭐⭐ 2 - Average");
        RadioButton r3 = new RadioButton("⭐⭐⭐ 3 - Good");
        RadioButton r4 = new RadioButton("⭐⭐⭐⭐ 4 - Very Good");
        RadioButton r5 = new RadioButton("⭐⭐⭐⭐⭐ 5 - Excellent");

        r1.setToggleGroup(ratingGroup);
        r2.setToggleGroup(ratingGroup);
        r3.setToggleGroup(ratingGroup);
        r4.setToggleGroup(ratingGroup);
        r5.setToggleGroup(ratingGroup);

        TextArea feedback = new TextArea();
        feedback.setPromptText("Write your feedback here...");
        feedback.setPrefHeight(100);

        Button submitBtn = new Button("Submit & Exit");
        submitBtn.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white; -fx-font-weight: bold;");

        submitBtn.setOnAction(e -> {

            RadioButton selected = (RadioButton) ratingGroup.getSelectedToggle();

            if (selected == null) {
                Alert alert = new Alert(Alert.AlertType.WARNING);
                alert.setContentText("Please select a rating before submitting.");
                alert.showAndWait();
                return;
            }

            String rating = selected.getText();
            String reviewText = feedback.getText();

            System.out.println("User Rating: " + rating);
            System.out.println("Feedback: " + reviewText);

            stage.close();   // finally close app
        });
        Button themeToggle = new Button("🌙 Toggle Dark Mode");

        themeToggle.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: black;" +
                        "-fx-font-weight: bold;"
        );
        themeToggle.setOnAction(e -> {
            darkMode = !darkMode;

            if (darkMode) {
                themeToggle.setText("☀ Light Mode");
            } else {
                themeToggle.setText("🌙 Dark Mode");
            }

            stage.getScene().getRoot().setStyle(backgroundStyle());
        });


        VBox layout = new VBox(15,
                title,
                subtitle,
                r1, r2, r3, r4, r5,
                feedback,
                submitBtn,
                themeToggle
        );


        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        layout.setStyle("-fx-background-color: linear-gradient(to bottom right, #fddb92, #d1fdff);");

        Scene scene = new Scene(layout, 500, 500);
        enableFullScreen(stage);
        stage.setScene(scene);
    }

    private void showTermsAndConditions(Stage stage, String examType, String subject) {

        Label title = new Label("📜 Terms & Conditions");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold;");

        TextArea termsText = new TextArea();
        termsText.setEditable(false);
        termsText.setWrapText(true);
        termsText.setText(
                "1. The exam duration is fixed.\n\n" +
                        "2. Switching windows more than 3 times will terminate the exam.\n\n" +
                        "3. Copying, screenshot or any malpractice is prohibited.\n\n" +
                        "4. Once started, exam cannot be paused.\n\n" +
                        "5. Your score will be recorded in leaderboard.\n\n" +
                        "6. By clicking 'I Agree', you accept all rules."
        );

        CheckBox agreeBox = new CheckBox("I Agree to the Terms & Conditions");

        Button startBtn = new Button("Start Exam");
        startBtn.setDisable(true);

        agreeBox.setOnAction(e -> {
            startBtn.setDisable(!agreeBox.isSelected());
        });

        startBtn.setOnAction(e -> {
            showTestInstructions(stage, examType, subject);
        });

        Button backBtn = new Button("Back");
        backBtn.setOnAction(e -> showSubjects(stage, examType));

        VBox layout = new VBox(15, title, termsText, agreeBox, startBtn, backBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        layout.setStyle(backgroundStyle());

        Scene scene = new Scene(layout);
        stage.setScene(scene);
        enableFullScreen(stage);
        stage.show();
    }

    private void showInformationPage(Stage stage) {

        // ===== Title =====
        Label title = new Label("📄 Candidate Information");
        title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");

        // ===== Fields =====
        TextField nameField = new TextField();
        nameField.setPromptText("Full Name");

        TextField cityField = new TextField();
        cityField.setPromptText("City");

        ComboBox<String> genderBox = new ComboBox<>();
        genderBox.getItems().addAll("Male", "Female", "Other");
        genderBox.setPromptText("Select Gender");

        TextField universityField = new TextField();
        universityField.setPromptText("University Name");

        TextField contactField = new TextField();
        contactField.setPromptText("Contact Number");

        TextField emailField = new TextField();
        emailField.setPromptText("Gmail Address");

        // Make fields wider
        nameField.setPrefWidth(300);
        cityField.setPrefWidth(300);
        universityField.setPrefWidth(300);
        contactField.setPrefWidth(300);
        emailField.setPrefWidth(300);
        genderBox.setPrefWidth(300);

        // ===== Buttons =====
        Button continueBtn = new Button("Next ➜");
        continueBtn.setStyle(
                "-fx-background-color: #ff9800;" +
                        "-fx-text-fill: white;" +
                        "-fx-font-weight: bold;" +
                        "-fx-background-radius: 10;"
        );

        Button exitBtn = new Button("Exit");
        exitBtn.setStyle(
                "-fx-background-color: #e53935;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 10;"
        );

        Button themeToggle = new Button("🌙 Dark Mode");
        themeToggle.setStyle(
                "-fx-background-color: #333;" +
                        "-fx-text-fill: white;" +
                        "-fx-background-radius: 10;"
        );

        Label errorLabel = new Label();
        errorLabel.setStyle("-fx-text-fill: #ff5252;");

        // ===== Card Layout =====
        VBox card = new VBox(15,
                title,
                nameField,
                cityField,
                genderBox,
                universityField,
                contactField,
                emailField,
                continueBtn,
                errorLabel,
                exitBtn,
                themeToggle
        );

        card.setAlignment(Pos.CENTER);
        card.setPadding(new Insets(30));
        card.setMaxWidth(400);
        card.setStyle(
                "-fx-background-color: #111;" +
                        "-fx-background-radius: 15;" +
                        "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.6), 15,0,0,5);"
        );

        StackPane root = new StackPane(card);
        root.setStyle("-fx-background-color: linear-gradient(to right, #f6b73c, #fdd692);");

        Scene scene = new Scene(root, 900, 600);
        enableFullScreen(stage);
        stage.setScene(scene);
        stage.show();

        // ===== Continue Button Action =====
        continueBtn.setOnAction(e -> {

            if (nameField.getText().isEmpty() ||
                    cityField.getText().isEmpty() ||
                    genderBox.getValue() == null ||
                    universityField.getText().isEmpty() ||
                    contactField.getText().isEmpty() ||
                    emailField.getText().isEmpty()) {

                errorLabel.setText("Please fill all fields!");
                return;
            }

            askCameraPermission(stage);
        });

        // ===== Exit Button =====
        exitBtn.setOnAction(e -> stage.close());

        // ===== Dark Mode Toggle =====
        // ===== Dark Mode Toggle =====
        themeToggle.setOnAction(e -> {

            if (!darkMode) {  // Switch to Dark Mode

                root.setStyle("-fx-background-color: #1e1e1e;");

                card.setStyle(
                        "-fx-background-color: #222;" +
                                "-fx-background-radius: 15;" +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.8), 20,0,0,5);"
                );

                title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: white;");
                errorLabel.setStyle("-fx-text-fill: #ff5252;");

                themeToggle.setText("☀ Light Mode");

                darkMode = true;

            } else {  // Switch to Light Mode

                root.setStyle("-fx-background-color: linear-gradient(to right, #f6b73c, #fdd692);");

                card.setStyle(
                        "-fx-background-color: white;" +
                                "-fx-background-radius: 15;" +
                                "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.3), 15,0,0,5);"
                );

                title.setStyle("-fx-font-size: 22px; -fx-font-weight: bold; -fx-text-fill: #ff6f00;");
                errorLabel.setStyle("-fx-text-fill: red;");

                themeToggle.setText("🌙 Dark Mode");

                darkMode = false;
            }
        });
    }

    private String generateCaptcha() {
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789";
        StringBuilder captcha = new StringBuilder();
        Random rand = new Random();

        for (int i = 0; i < 6; i++) {
            captcha.append(chars.charAt(rand.nextInt(chars.length())));
        }

        return captcha.toString();
    }
    private void showTestInstructions(Stage stage, String examType, String subject) {

        Label title = new Label("📋 Exam Instructions");
        title.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        TextArea instructions = new TextArea();
        instructions.setEditable(false);
        instructions.setWrapText(true);
        instructions.setText(
                "🔹 Read all questions carefully.\n\n" +
                        "🔹 Total duration: 10 minutes.\n\n" +
                        "🔹 Do not switch tabs or minimize window.\n\n" +
                        "🔹 Do not press ALT, CTRL, or WINDOWS key.\n\n" +
                        "🔹 Camera & Microphone must stay ON.\n\n" +
                        "🔹 After 3 suspicious activities, exam will terminate.\n\n" +
                        "🔹 Do not refresh or close the application.\n\n" +
                        "🔹 Your score will be recorded in leaderboard.\n\n" +
                        "Click 'I Understand' to continue."
        );

        CheckBox agreeBox = new CheckBox("I Understand the Instructions");
        Button startBtn = new Button("Start Exam");
        startBtn.setDisable(true);

        agreeBox.setOnAction(e -> startBtn.setDisable(!agreeBox.isSelected()));

        startBtn.setOnAction(e -> {
            startExam(stage, examType, subject);
        });

        VBox layout = new VBox(20, title, instructions, agreeBox, startBtn);
        layout.setAlignment(Pos.CENTER);
        layout.setPadding(new Insets(30));
        layout.setStyle(backgroundStyle());

        Scene scene = new Scene(layout);
        stage.setScene(scene);
        enableFullScreen(stage);
        stage.show();
    }
//    private void startRecording() {
//
//        recording = true;
//
//        videoFolder = new File(System.getProperty("user.home") + "/Desktop/exam_recording");
//        if (!videoFolder.exists()) {
//            videoFolder.mkdirs();
//        }
//
//        new Thread(() -> {
//
//            int frameCount = 0;
//
//            while (recording) {
//                try {
//                    BufferedImage image = webcam.getImage();
//
//                    File file = new File(videoFolder,
//                            "frame_" + frameCount + ".jpg");
//
//                    ImageIO.write(image, "JPG", file);
//
//                    frameCount++;
//
//                    Thread.sleep(200); // capture every 200ms
//
//                } catch (Exception e) {
//                    e.printStackTrace();
//                }
//            }
//
//        }).start();
//    }
//private Java2DFrameConverter converter = new Java2DFrameConverter();

//    private FFmpegFrameRecorder recorder;
//    private OpenCVFrameConverter.ToMat converter = new OpenCVFrameConverter.ToMat();

    public void startRecording() {

        try {

            webcam = Webcam.getDefault();

            if (webcam != null && webcam.isOpen()) {
                webcam.close();
            }

            webcam.open();

            int width = webcam.getViewSize().width;
            int height = webcam.getViewSize().height;

            // ✅ Desktop path
            String outputPath = "C:\\Users\\ASUS\\Desktop\\exam_recording.avi";

            recorder = new FFmpegFrameRecorder(outputPath, width, height);
            recorder.setFormat("avi");
            recorder.setFrameRate(30);
            recorder.setVideoCodec(avcodec.AV_CODEC_ID_H264);

            recorder.start();
            recording = true;

            System.out.println("Recording started on Desktop...");

            Java2DFrameConverter converter = new Java2DFrameConverter();

            new Thread(() -> {
                try {
                    while (recording) {

                        BufferedImage image = webcam.getImage();
                        if (image == null) continue;

                        Frame frame = converter.convert(image);
                        recorder.record(frame);

                    }
                } catch (Exception e) {
                    e.printStackTrace();
                }
            }).start();

        } catch (Exception e) {
            e.printStackTrace();
        }

    } public void stopRecording() {

        try {

            recording = false;

            // little delay to allow last frame write
            Thread.sleep(500);

            if (recorder != null) {
                recorder.stop();
                recorder.release();
                recorder = null;
            }

            if (webcam != null && webcam.isOpen()) {
                webcam.close();
            }

            System.out.println("Recording saved successfully on Desktop!");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    public static void main(String[] args) {
        launch();
    }
}
