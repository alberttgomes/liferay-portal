/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import React from 'react';

import MigrationPanel from './MigrationPanel';

interface IProps {
	className: string;
	label: string;
	messages: string[];
	sessionKey: string;
}

export default function MigrationMessages({
	className,
	label,
	messages,
	sessionKey,
}: IProps) {
	if (!messages.length) {
		return null;
	}

	return (
		<MigrationPanel
			sessionKey={sessionKey}
			title={label}
			titleClassName={className}
		>
			<ul>
				{messages.map((message, index) => (
					<li key={index}>{message}</li>
				))}
			</ul>
		</MigrationPanel>
	);
}
