import com.github.sarxos.webcam.Webcam;

public class CameraTest1 {

    public static void main(String[] args) throws Exception {

        Webcam webcam = Webcam.getDefault();
        webcam.open();

        System.out.println("Camera opened successfully!");

        Thread.sleep(5000);

        webcam.close();

        System.out.println("Camera closed successfully!");
    }
}