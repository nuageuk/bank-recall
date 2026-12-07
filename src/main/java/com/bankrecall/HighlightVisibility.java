package com.bankrecall;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HighlightVisibility
{
	ALWAYS("Always"),
	RECALL_ONLY("Recall only");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
