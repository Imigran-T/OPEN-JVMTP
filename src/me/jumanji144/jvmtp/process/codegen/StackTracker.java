package me.jumanji144.jvmtp.process.codegen;

public class StackTracker {
    public static final String STACK_NAME = "stack";
    int sp = -1;

    public int sp() {
        return this.sp;
    }

    public void setSp(int index) {
        this.sp = index;
    }

    public void push() {
        this.sp++;
    }

    public void pop() {
        this.sp--;
    }
}
