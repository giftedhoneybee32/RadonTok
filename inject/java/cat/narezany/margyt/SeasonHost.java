package cat.narezany.margyt;

import java.util.function.Consumer;

public interface SeasonHost {
    void close();
    void finish(Consumer<String> answer);
    boolean over();
    String language();
    void note(String said);
}
