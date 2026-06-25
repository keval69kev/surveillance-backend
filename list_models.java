import ai.djl.Application;
import ai.djl.repository.zoo.Criteria;
import ai.djl.repository.zoo.ModelZoo;
import ai.djl.repository.zoo.ZooModel;
import java.util.Map;

public class list_models {
    public static void main(String[] args) throws Exception {
        Map<Application, java.util.List<ai.djl.repository.zoo.ModelLoader>> loaders = ModelZoo.getModelZoo("PyTorch").getModelLoaders();
        for (ai.djl.repository.zoo.ModelLoader loader : loaders.get(Application.CV.OBJECT_DETECTION)) {
            System.out.println(loader.getArtifactId());
        }
    }
}
