package ru.practice19.messenger;

public class Profile {
    public String name, state, login;
    public int age, stateSignal;

    public Profile() {}

    public Profile(String name, String state, int age, String login, int stateSignal) {
        this.name = name;
        this.state = state;
        this.age = age;
        this.login = login;
        this.stateSignal = stateSignal;
    }
}
