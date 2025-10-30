package com.ringme.superapp.api.dto;

import com.ringme.superapp.api.utils.ReengCode;

import java.util.List;

public class JsonBlock extends JsonBase {

	private List<String> blockList;

	private List<String> blockChat;
	private List<String> blockPush;

	public JsonBlock() {

	}

	public JsonBlock(ReengCode reengCode) {
		this.code = ReengCode.SUCCESSFUL.getValue();
		this.desc = ReengCode.SUCCESSFUL.getDesc();
	}

	public List<String> getBlockList() {
		return blockList;
	}

	public void setBlockList(List<String> blockList) {
		this.blockList = blockList;
	}

	public List<String> getBlockChat() {
		return blockChat;
	}

	public void setBlockChat(List<String> blockChat) {
		this.blockChat = blockChat;
	}

	public List<String> getBlockPush() {
		return blockPush;
	}

	public void setBlockPush(List<String> blockPush) {
		this.blockPush = blockPush;
	}

}
