module br.com.simulador.irpf {
    requires javafx.controls;
    requires javafx.fxml;
    requires javafx.web;
    requires jdk.jsobject;   // ponte JavaScript -> Java (netscape.javascript.JSObject)

    opens br.com.simulador.irpf to javafx.fxml;
    exports br.com.simulador.irpf;
}
