import ai.djl.Application;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelZoo;
import ai.djl.repository.zoo.ZooModel;
import ai.djl.modality.cv.Image;
import ai.djl.modality.cv.output.DetectedObjects;

public class test_yolo {
    public static void main(String[] args) throws Exception {
        Criteria<Image, DetectedObjects> criteria = Criteria.builder()
            .optApplication(Application.CV.OBJECT_DETECTION)
            .setTypes(Image.class, DetectedObjects.class)
            .optFilter("backbone", "yolov5s")
            .optEngine("PyTorch")
            .build();
        ZooModel<Image, DetectedObjects> model = ModelZoo.loadModel(criteria);
        System.out.println("Model loaded successfully: " + model.getName());
    }
}
