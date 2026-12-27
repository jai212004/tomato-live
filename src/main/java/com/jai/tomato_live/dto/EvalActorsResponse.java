package com.jai.tomato_live.dto;

import java.util.List;

public record EvalActorsResponse(List<RiderToken> riders , List<ActorToken> restaurants , List<ActorToken> customers) {
}
