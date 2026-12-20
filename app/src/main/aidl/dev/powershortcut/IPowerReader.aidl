package dev.powershortcut;

interface IPowerReader {
    oneway void destroy() = 16777114;
    void start() = 0;
    String status() = 1;
    void setShortcut(boolean wallet, boolean automaticNfc, boolean deferSleep, boolean longPress) = 2;
}
