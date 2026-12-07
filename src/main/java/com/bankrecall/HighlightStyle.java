package com.bankrecall;

import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public enum HighlightStyle
{
	BOX("Box"),
	OUTLINE("Outline");

	private final String name;

	@Override
	public String toString()
	{
		return name;
	}
}
