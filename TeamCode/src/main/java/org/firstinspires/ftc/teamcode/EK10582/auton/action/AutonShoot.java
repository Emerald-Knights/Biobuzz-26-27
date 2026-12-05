package org.firstinspires.ftc.teamcode.EK10582.auton.action;


//import com.qualcomm.robotcore.hardware.DcMotor;
//import com.qualcomm.robotcore.hardware.PIDFCoefficients;
import com.qualcomm.robotcore.util.ElapsedTime;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.Robot;
import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;
//import org.firstinspires.ftc.teamcode.EK10582.subsystem.SubsystemConstants;


public class AutonShoot extends Action {


    private enum State {

        UNSTUCK,

        WAIT,
        SHOOT,
        FINISHED
    }


    private State currentState = State.SHOOT;
    private final ElapsedTime stateTimer = new ElapsedTime();
    private final ElapsedTime totalTimer = new ElapsedTime();


    @Override
    public void start() {
        totalTimer.reset();
        stateTimer.reset();
        setInternalState(State.UNSTUCK);
    }


    @Override
    public void update() {

        switch (currentState) {
            //kinda same logic as the AutonIntake unstuck idea
            case UNSTUCK:
//                Robot.getInstance().intake.reverseIntake = true;
                Robot.getInstance().turret.reverseLaunch = true;
                if (stateTimer.milliseconds() >= 2500) {
                    setInternalState(State.WAIT);
                }
                break;

            case WAIT:
//                Robot.getInstance().intake.reverseIntake = false;
                Robot.getInstance().turret.reverseLaunch = false;
                Robot.getInstance().turret.activeLaunch = true;
                if (stateTimer.milliseconds() >= 5000) {
                    setInternalState(State.SHOOT);
                }
                break;

            case SHOOT:
                Robot.getInstance().intake.activeIntake = true;
                Robot.getInstance().transfer.activeTransfer = true;
                if (stateTimer.milliseconds() >= 3500) {
                    setInternalState(State.FINISHED);
                }
                break;
            case FINISHED:
                stopAll();
                isComplete = true;
                break;
        }
    }


    private void setInternalState(State newState) {
        if (currentState != newState) {
            currentState = newState;
            stateTimer.reset();
        }
    }


    private void stopAll() {
        Robot.getInstance().turret.activeLaunch = false;
        Robot.getInstance().intake.activeIntake = true; //am i tweaking or should these both be false
        Robot.getInstance().transfer.activeTransfer = true;
//        Robot.getInstance().transferServo.setPosition(SubsystemConstants.GOPOSITION);
//        Robot.getInstance().inServo.setPosition(SubsystemConstants.TRANSFER_REST);
    }


    @Override
    public void end() {
        stopAll();
    }
}

