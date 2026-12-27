package com.autolookminer;

import java.util.ArrayList;
import java.util.List;

public class Profile {
    public String name = "profil";
    public List<Step> steps = new ArrayList<>();

    public Profile() {}

    public Profile(String name) {
        this.name = name;
    }
}
