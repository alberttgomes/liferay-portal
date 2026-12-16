/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

import ClayPanel from '@clayui/panel';
import {useSessionState} from 'frontend-js-components-web';
import React from 'react';

interface IProps {
	children: React.ReactNode | ((expanded: boolean) => React.ReactNode);
	className?: string;
	sessionKey: string;
	title: string;
	titleClassName?: string;
}

export default function MigrationPanel({
	children,
	className,
	sessionKey,
	title,
	titleClassName,
}: IProps) {
	const [expanded, setExpanded] = useSessionState<boolean>(sessionKey);

	return (
		<ClayPanel
			className={className}
			collapsable
			displayTitle={
				<ClayPanel.Title className={titleClassName}>
					{title}
				</ClayPanel.Title>
			}
			displayType="unstyled"
			expanded={!!expanded}
			onExpandedChange={setExpanded}
			showCollapseIcon
			style={
				{
					'--panel-header-collapse-icon-right': '0',
				} as React.CSSProperties
			}
		>
			<ClayPanel.Body>
				{typeof children === 'function'
					? children(!!expanded)
					: children}
			</ClayPanel.Body>
		</ClayPanel>
	);
}
