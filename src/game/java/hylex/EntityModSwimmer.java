package hylex;

import net.minecraft.block.material.Material;
import net.minecraft.entity.passive.EntityWaterMob;
import net.minecraft.util.BlockPos;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public abstract class EntityModSwimmer extends EntityWaterMob {
	private float vx, vy, vz;
	private int turnTimer;

	public EntityModSwimmer(World world) {
		super(world);
		this.setSize(0.8F, 0.6F);
	}

	protected float swimSpeed() {
		return 0.12F;
	}

	public float getEyeHeight() {
		return this.height * 0.5F;
	}

	protected boolean canTriggerWalking() {
		return false;
	}

	public boolean getCanSpawnHere() {
		return this.posY > 30.0D && this.posY < (double) this.worldObj.func_181545_F()
				&& this.worldObj.getBlockState(new BlockPos(this)).getBlock().getMaterial() == Material.water;
	}

	public void onLivingUpdate() {
		super.onLivingUpdate();
		if (this.worldObj.isRemote) {
			return;
		}
		if (this.isInWater()) {
			float s = this.swimSpeed();
			if (--this.turnTimer <= 0) {
				this.turnTimer = 40 + this.rand.nextInt(60);
				float a = this.rand.nextFloat() * (float) Math.PI * 2.0F;
				this.vx = MathHelper.cos(a) * s;
				this.vz = MathHelper.sin(a) * s;
				this.vy = (this.rand.nextFloat() - 0.5F) * s * 0.6F;
			}
			if (this.worldObj.getBlockState(new BlockPos(this.posX, this.posY + 0.7D, this.posZ)).getBlock()
					.getMaterial() != Material.water && this.vy > 0.0F) {
				this.vy = -0.02F; 
			}
			this.motionX = this.vx;
			this.motionY = this.vy;
			this.motionZ = this.vz;
			this.renderYawOffset += (-((float) MathHelper.func_181159_b(this.vx, this.vz)) * 180.0F
					/ (float) Math.PI - this.renderYawOffset) * 0.1F;
			this.rotationYaw = this.renderYawOffset;
		} else {
			this.motionX = 0.0D;
			this.motionY = (this.motionY - 0.08D) * 0.98D;
			this.motionZ = 0.0D;
		}
	}

	public void moveEntityWithHeading(float strafe, float forward) {
		this.moveEntity(this.motionX, this.motionY, this.motionZ);
	}
}
