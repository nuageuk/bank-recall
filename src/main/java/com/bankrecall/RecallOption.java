package com.bankrecall;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
enum RecallOption
{
	ALL("Recall All"),
	EQUIPMENT("Recall Equipment"),
	INVENTORY("Recall Inventory"),
	CLEAR("Clear Recall");

	private final String label;
}
