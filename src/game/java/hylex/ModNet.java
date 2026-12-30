package hylex;

import java.util.HashMap;
import java.util.Map;

import net.lax1dude.eaglercraft.v1_8.netty.Unpooled;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.NetHandlerPlayClient;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.PacketBuffer;
import net.minecraft.network.play.client.C17PacketCustomPayload;
import net.minecraft.network.play.server.S3FPacketCustomPayload;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

public final class ModNet {

	private static final String CHANNEL = "HX|Mod";
	private static final int MAX_TO_SERVER = 32767;

	public interface ServerReceiver {
		void receive(EntityPlayerMP player, NBTTagCompound data);
	}

	public interface ClientReceiver {
		void receive(NBTTagCompound data);
	}

	private static final Map<String, ServerReceiver> SERVER = new HashMap<String, ServerReceiver>();
	private static final Map<String, ClientReceiver> CLIENT = new HashMap<String, ClientReceiver>();

	private ModNet() {
	}

	public static void onServer(String id, ServerReceiver receiver) {
		SERVER.put(id, receiver);
	}

	public static void onClient(String id, ClientReceiver receiver) {
		CLIENT.put(id, receiver);
	}

	private static PacketBuffer encode(String id, NBTTagCompound data) {
		PacketBuffer buf = new PacketBuffer(Unpooled.buffer());
		buf.writeString(id);
		buf.writeNBTTagCompoundToBuffer(data != null ? data : new NBTTagCompound());
		return buf;
	}

	public static void sendToServer(String id, NBTTagCompound data) {
		NetHandlerPlayClient net = Minecraft.getMinecraft().getNetHandler();
		if (net == null) {
			return;
		}
		PacketBuffer buf = encode(id, data);
		if (buf.writerIndex() > MAX_TO_SERVER) {
			System.out.println("[Hylex] packet '" + id + "' is too big to send to the server");
			return;
		}
		net.addToSendQueue(new C17PacketCustomPayload(CHANNEL, buf));
	}

	public static void sendTo(EntityPlayer player, String id, NBTTagCompound data) {
		if (player instanceof EntityPlayerMP && ((EntityPlayerMP) player).playerNetServerHandler != null) {
			((EntityPlayerMP) player).playerNetServerHandler
					.sendPacket(new S3FPacketCustomPayload(CHANNEL, encode(id, data)));
		}
	}

	public static void sendToWorld(World world, String id, NBTTagCompound data) {
		for (EntityPlayer p : world.playerEntities.toArray(new EntityPlayer[0])) {
			sendTo(p, id, data);
		}
	}

	public static void sendToAll(MinecraftServer server, String id, NBTTagCompound data) {
		for (WorldServer world : server.worldServers) {
			if (world != null) {
				sendToWorld(world, id, data);
			}
		}
	}

	public static boolean receiveOnServer(EntityPlayerMP player, C17PacketCustomPayload packet) {
		if (!CHANNEL.equals(packet.getChannelName())) {
			return false;
		}
		try {
			PacketBuffer buf = packet.getBufferData();
			String id = buf.readStringFromBuffer(256);
			ServerReceiver r = SERVER.get(id);
			if (r != null) {
				r.receive(player, buf.readNBTTagCompoundFromBuffer());
			}
		} catch (Throwable t) {
			System.out.println("[Hylex] bad packet from client: " + t);
			t.printStackTrace();
		}
		return true;
	}

	public static boolean receiveOnClient(S3FPacketCustomPayload packet) {
		if (!CHANNEL.equals(packet.getChannelName())) {
			return false;
		}
		try {
			PacketBuffer buf = packet.getBufferData();
			String id = buf.readStringFromBuffer(256);
			ClientReceiver r = CLIENT.get(id);
			if (r != null) {
				r.receive(buf.readNBTTagCompoundFromBuffer());
			}
		} catch (Throwable t) {
			System.out.println("[Hylex] bad packet from server: " + t);
			t.printStackTrace();
		}
		return true;
	}
}
