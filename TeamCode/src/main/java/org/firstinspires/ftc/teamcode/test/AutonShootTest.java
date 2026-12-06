package org.firstinspires.ftc.teamcode.test;

import com.qualcomm.robotcore.eventloop.opmode.Autonomous;
import com.qualcomm.robotcore.util.ElapsedTime;

import org.firstinspires.ftc.teamcode.EK10582.auton.AutonBase;
import org.firstinspires.ftc.teamcode.EK10582.auton.action.AutonShoot;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants.TrackingGoal;

@Autonomous(name = "AutonShoot Test", group = "test")
public class AutonShootTest extends AutonBase {

    @Override
    public void runOpMode() {
        waitForStart();   // AutonBase's version: sets isAuton = true and calls robot.init()

        //aims at the front red hive, the one the front start spot (56, 8) shoots at
        AutonShoot shoot = new AutonShoot(TrackingGoal.REDFRONT);
        ElapsedTime timer = new ElapsedTime();
        shoot.start();

        while (opModeIsActive() && !shoot.isComplete) {
            shoot.update();
            //what the shoot action is doing: spinning up, feeding (and why it started), or done
            allTelemetry.addData("SHOOT", AutonShoot.getStatus());
            robot.update();

            telemetry.addData("Time (ms)", timer.milliseconds());
            telemetry.addData("Launch power", robot.launchMotor.getPower());
            telemetry.update();
        }
        shoot.end();

        telemetry.addData("Done in (ms)", timer.milliseconds());
        telemetry.update();
        while (opModeIsActive()) { idle(); }   // keep the result on screen
    }
}
