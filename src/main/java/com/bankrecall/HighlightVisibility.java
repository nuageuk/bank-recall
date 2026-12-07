package com.bankrecall;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HighlightVisibility
{
	ALWAYS("Always"),
	RECALL_ONLY("Recall only"),
	OFF("Off");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
