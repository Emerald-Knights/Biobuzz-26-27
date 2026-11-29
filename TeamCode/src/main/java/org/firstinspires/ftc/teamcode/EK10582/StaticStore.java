package org.firstinspires.ftc.teamcode.EK10582;

import com.pedropathing.follower.Follower;
import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.EK10582.auton.action.Action;

public class StaticStore extends Action {
    public boolean isComplete = false;
    static Pose currentPose = new Pose(0,0);
    Follower follower;


    public void start() {
        currentPose = null;

    }

    public void update() {
        currentPose = follower.pose();
    }

    public void end() {}

    public static Pose getCurrentPose() {
        return currentPose;
    }


}


