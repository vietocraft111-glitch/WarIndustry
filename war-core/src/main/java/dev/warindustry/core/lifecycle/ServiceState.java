package dev.warindustry.core.lifecycle;

public enum ServiceState {
    NOT_STARTED("не запущена"),
    STARTING("запускается"),
    READY("готова"),
    FAILED("ошибка запуска"),
    STOPPED("остановлена");

    private final String title;

    ServiceState(String title) {
        this.title = title;
    }

    public String title() {
        return title;
    }
}
