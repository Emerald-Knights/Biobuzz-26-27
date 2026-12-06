package org.firstinspires.ftc.teamcode.EK10582.auton;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;

import com.pedropathing.api.PoseFactory;
import com.pedropathing.math.Pose;

import org.firstinspires.ftc.teamcode.EK10582.auton.action.AutonFlowerDown;
import org.firstinspires.ftc.teamcode.EK10582.auton.action.AutonFlowerUp;
import org.firstinspires.ftc.teamcode.EK10582.auton.action.AutonIntake;
import org.firstinspires.ftc.teamcode.EK10582.auton.action.AutonShoot;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal;

import static com.pedropathing.api.Paths.*;

import com.pedropathing.paths.Path;

import static com.pedropathing.ivy.commands.Commands.waitMs;
import static com.pedropathing.ivy.pedro.PedroCommands.follow;
import static com.pedropathing.ivy.groups.Groups.sequential;

@Autonomous
public class FrontTwo extends AutonBase{

    protected PoseFactory poseFactory() {
        return PoseFactory.degrees();
    }

    private final PoseFactory frontTwo = poseFactory();
    // our poses
    private final Pose startPose = frontTwo.of(56, 8, 90);
    private final Pose garden = frontTwo.of(36, 8, 180);
    private final Pose gardenComplete = frontTwo.of(8, 8, 180);
    private final Pose backShoot = frontTwo.of(47, 121, 286);
    private final Pose flower2 = frontTwo.of(47, 121, 90);
    private final Pose flower2Complete = frontTwo.of(47, 129, 90);
    private final Pose flower3 = frontTwo.of(18, 47, 180);
    private final Pose flower3Complete = frontTwo.of(13, 47, 180);
    private final Pose insurance = frontTwo.of(36, 110, 310);
    private final Pose park = frontTwo.of(9, 95, 90); //i changed this to be 90 from 270, test if this works


    private final Pose controlPose1 = frontTwo.of(45, 27, 0);
    private final Pose controlPose2 = frontTwo.of(40, 118, 0);
    private final Pose controlPose3 = frontTwo.of(27, 87, 0);



    private Path toGarden() {
        return curve(startPose, controlPose1, garden).linear(startPose, garden);

    }
    private Path garden() {
        return line(garden, gardenComplete).linear(garden, gardenComplete);

    }
    private Path shoot1() {
        return curve(gardenComplete, controlPose2, backShoot).linear(gardenComplete, backShoot);

    }
    private Path flower2() {
        return line(backShoot, flower2).linear(backShoot, flower2);

    }
    private Path flower2in() {
        return line(flower2, flower2Complete).linear(flower2, flower2Complete);

    }
    private Path flower2out() {
        return line(flower2Complete, flower2).linear(flower2Complete, flower2);

    }
    private Path shoot2() {
        return line(flower2, backShoot).linear(flower2, backShoot);

    }
    private Path flower3() {
        return curve(backShoot, controlPose3, flower3).linear(backShoot, flower3);

    }
    private Path flower3in() {
        return line(flower3, flower3Complete).linear(flower3, flower3Complete);

    }
    private Path flower3out() {
        return line(flower3Complete, flower3).linear(flower3Complete, flower3);
    }
    private Path insurance() {
        return line(flower3, insurance).linear(flower3, insurance);
    }
    private Path park() {
        return line(insurance, park).linear(insurance, park);
    }

    @Override
    protected Pose startPose() {
        return startPose;
    }

    @Override
    protected void autonTelemetry() {
        allTelemetry.addData("X", follower.pose().x());
        allTelemetry.addData("Y", follower.pose().y());
        allTelemetry.addData("Heading", Math.toDegrees(follower.pose().heading()));
        allTelemetry.addData("Follower Mode", follower.mode());
    }

    @Override
    public void runOpMode() {
        waitForStart(); // creates the follower at startPose()
        run(sequential(
                action(new AutonShoot(TrackingGoal.REDFRONT)),
                follow(follower, toGarden()),
                action(new AutonFlowerDown()),
                action(new AutonIntake()),
                //intake while moving
                follow(follower, garden()),
                action(new AutonFlowerUp()),
                follow(follower, shoot1()),
                action(new AutonShoot(TrackingGoal.REDBACK)),
                follow(follower, flower2()),
                action(new AutonFlowerDown()),
                follow(follower, flower2in()),
                action(new AutonIntake()),
                follow(follower, flower2out()),
                action(new AutonFlowerUp()),
                follow(follower, shoot2()),
                action(new AutonShoot(TrackingGoal.REDBACK)),
                follow(follower, flower3()),
                action(new AutonFlowerDown()),
                follow(follower, flower3in()),
                action(new AutonIntake()),
                follow(follower, flower3out()),
                action(new AutonFlowerUp()),
                follow(follower, insurance()),
                action(new AutonShoot(TrackingGoal.REDBACK)),
                follow(follower, park()),
                waitMs(2000)
        ));
    }
}
