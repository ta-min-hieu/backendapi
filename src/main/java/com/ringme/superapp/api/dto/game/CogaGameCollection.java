package com.ringme.superapp.api.dto.game;

import java.util.ArrayList;
import java.util.List;

public class CogaGameCollection {

	List<CogaGame> listGame = new ArrayList<CogaGame>();
	List<Banner> listBanner = new ArrayList<Banner>();

	public List<CogaGame> getListGame() {
		return listGame;
	}

	public void setListGame(List<CogaGame> listGame) {
		this.listGame = listGame;
	}

	public List<Banner> getListBanner() {
		return listBanner;
	}

	public void setListBanner(List<Banner> listBanner) {
		this.listBanner = listBanner;
	}

}
